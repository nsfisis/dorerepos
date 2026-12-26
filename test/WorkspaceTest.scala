package dorerepos

class WorkspaceTest extends munit.FunSuite:
  private val workspace = FunFixture[Workspace](
    setup = _ => Workspace(os.temp.dir(deleteOnExit = false)),
    teardown = w => os.remove.all(w.root)
  )

  private def git(cwd: os.Path, args: String*): Unit =
    val identity =
      Seq("-c", "user.name=test", "-c", "user.email=test@example.com", "-c", "commit.gpgsign=false")
    os.call(Seq("git") ++ identity ++ args, cwd = cwd, stderr = os.Pipe): Unit

  /** Creates `<owner>/<name>` with one commit that is pushed to a bare repository. */
  private def pushedRepo(w: Workspace, owner: String, name: String): LocalRepo =
    val remote = w.root / s"$name.git"
    val path = w.pathOf(owner, name)
    os.makeDir.all(path)
    git(w.root, "init", "--quiet", "--bare", remote.toString)
    git(path, "init", "--quiet", "--initial-branch=main")
    git(path, "remote", "add", "origin", remote.toString)
    os.write(path / "file", "1")
    git(path, "add", ".")
    git(path, "commit", "--quiet", "-m", "first")
    git(path, "push", "--quiet", "-u", "origin", "main")
    LocalRepo(owner, name, path)

  workspace.test("list finds only repositories two levels deep"): w =>
    assertEquals(Workspace(w.root / "missing").list(), Seq.empty)
    val b = pushedRepo(w, "b", "x")
    val a = pushedRepo(w, "a", "y")
    os.makeDir.all(w.root / "a" / "not-a-repo")
    os.makeDir.all(w.root / "a" / "submodule")
    os.write(w.root / "a" / "submodule" / ".git", "gitdir: ../y/.git/modules/submodule")
    assertEquals(w.list(), Seq(a, b))

  workspace.test("find resolves bare names unless ambiguous"): w =>
    val a = pushedRepo(w, "a", "x")
    assertEquals(w.find(RepoSpec(None, "x")), Right(a))
    assertEquals(w.find(RepoSpec(Some("a"), "x")), Right(a))
    assert(w.find(RepoSpec(Some("b"), "x")).isLeft)
    os.makeDir.all(w.pathOf("b", "x") / ".git")
    assert(w.find(RepoSpec(None, "x")).left.exists(_.contains("ambiguous")))

  workspace.test("remove deletes the empty owner directory, but not siblings"): w =>
    val x = pushedRepo(w, "a", "x")
    val y = pushedRepo(w, "a", "y")
    w.remove(x)
    assertEquals(w.list(), Seq(y))
    w.remove(y)
    assert(!os.exists(w.root / "a"))

  workspace.test("unsavedWork is empty when everything is pushed"): w =>
    assertEquals(Git.unsavedWork(pushedRepo(w, "a", "x").path), Right(Seq.empty))

  workspace.test("unsavedWork is empty for a repository without commits"): w =>
    val path = w.pathOf("a", "x")
    os.makeDir.all(path)
    git(path, "init", "--quiet")
    assertEquals(Git.unsavedWork(path), Right(Seq.empty))

  workspace.test("unsavedWork detects modified and untracked files"): w =>
    val modified = pushedRepo(w, "a", "x").path
    os.write.over(modified / "file", "2")
    assertEquals(Git.unsavedWork(modified), Right(Seq("uncommitted changes")))
    val untracked = pushedRepo(w, "a", "y").path
    git(untracked, "config", "status.showUntrackedFiles", "no")
    os.write(untracked / "new", "")
    assertEquals(Git.unsavedWork(untracked), Right(Seq("uncommitted changes")))

  workspace.test("unsavedWork detects stashes"): w =>
    val path = pushedRepo(w, "a", "x").path
    os.write.over(path / "file", "2")
    git(path, "stash", "--quiet")
    assertEquals(Git.unsavedWork(path), Right(Seq("stashed changes")))

  workspace.test("unsavedWork detects unpushed commits on any branch or a detached HEAD"): w =>
    val branch = pushedRepo(w, "a", "x").path
    git(branch, "switch", "--quiet", "-c", "topic")
    git(branch, "commit", "--quiet", "--allow-empty", "-m", "second")
    git(branch, "switch", "--quiet", "main")
    assertEquals(Git.unsavedWork(branch), Right(Seq("unpushed commits")))
    val detached = pushedRepo(w, "a", "y").path
    git(detached, "switch", "--quiet", "--detach")
    git(detached, "commit", "--quiet", "--allow-empty", "-m", "second")
    assertEquals(Git.unsavedWork(detached), Right(Seq("unpushed commits")))

  workspace.test("unsavedWork detects commits in a repository without remotes"): w =>
    val path = pushedRepo(w, "a", "x").path
    git(path, "remote", "remove", "origin")
    assertEquals(Git.unsavedWork(path), Right(Seq("unpushed commits")))

  workspace.test("unsavedWork detects linked worktrees"): w =>
    val path = pushedRepo(w, "a", "x").path
    git(path, "worktree", "add", "--quiet", "--detach", (w.root / "linked").toString)
    assertEquals(Git.unsavedWork(path), Right(Seq("linked worktrees")))

  workspace.test("unsavedWork fails on a broken repository"): w =>
    val path = w.pathOf("a", "x")
    os.makeDir.all(path / ".git")
    assert(Git.unsavedWork(path).isLeft)
end WorkspaceTest
