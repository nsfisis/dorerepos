package dorerepos

/** Read-only inspection of a local repository. */
object Git:
  /** Returns kinds of unsaved work, e.g., dirty changes, unpushed commits, for a repository. */
  def unsavedWork(repo: os.Path): Either[String, Seq[String]] =
    for
      status <- git(
        repo,
        "status",
        "--porcelain",
        "--untracked-files=normal",
        "--ignore-submodules=none"
      )
      stash <- git(repo, "for-each-ref", "refs/stash")
      head = git(repo, "rev-parse", "--verify", "--quiet", "HEAD").toOption.map(_ => "HEAD")
      unpushed <- git(
        repo,
        (Seq("rev-list", "--max-count=1") ++ head ++ Seq("--branches", "--not", "--remotes"))*
      )
      worktrees <- git(repo, "worktree", "list", "--porcelain")
      // The main worktree always comes first.
      linkedWorktrees = worktrees.linesIterator.filter(_.startsWith("worktree ")).drop(1)
    yield Seq(
      Option.when(status.nonEmpty)("uncommitted changes"),
      Option.when(stash.nonEmpty)("stashed changes"),
      Option.when(unpushed.nonEmpty)("unpushed commits"),
      Option.when(linkedWorktrees.nonEmpty)("linked worktrees")
    ).flatten

  private def git(repo: os.Path, args: String*): Either[String, String] =
    val command = Seq("git", s"--git-dir=${repo / ".git"}", s"--work-tree=$repo") ++ args
    val result = os.call(command, cwd = repo, check = false, stderr = os.Pipe)
    if result.exitCode == 0 then Right(result.out.trim())
    else Left(s"git ${args.head} failed: ${result.err.trim()}")
end Git
