package dorerepos

/** A repository that exists locally at `<root>/<owner>/<name>`. */
final case class LocalRepo(owner: String, name: String, path: os.Path):
  def fullName: String = s"$owner/$name"

/** The directory tree that holds all the repositories. */
final class Workspace(val root: os.Path):
  def pathOf(owner: String, name: String): os.Path = root / owner / name

  def list(): Seq[LocalRepo] =
    for
      ownerDir <- subdirectories(root)
      repoDir <- subdirectories(ownerDir)
      if isRepository(repoDir)
    yield LocalRepo(ownerDir.last, repoDir.last, repoDir)

  def find(spec: RepoSpec): Either[String, LocalRepo] =
    spec.owner match
      case Some(owner) =>
        val path = pathOf(owner, spec.name)
        if isRepository(path) then Right(LocalRepo(owner, spec.name, path))
        else Left(s"no such repository: $path")
      case None =>
        list().filter(_.name == spec.name) match
          case Seq(repo) => Right(repo)
          case Seq()     => Left(s"no such repository: ${spec.name}")
          case repos     =>
            Left(
              s"ambiguous repository name: ${spec.name} (${repos.map(_.fullName).mkString(", ")})"
            )

  def remove(repo: LocalRepo): Unit =
    os.remove.all(repo.path)
    removeOwnerIfEmpty(repo.owner)

  def removeOwnerIfEmpty(owner: String): Unit =
    val dir = root / owner
    if os.isDir(dir, followLinks = false)
      && os.list(dir).isEmpty
    then os.remove(dir)

  // Submodules and linked worktrees have a `.git` file, not a directory. They belong to another repository.
  private def isRepository(path: os.Path): Boolean = os.isDir(
    path / ".git",
    followLinks = false
  )

  private def subdirectories(dir: os.Path): Seq[os.Path] =
    if os.isDir(dir) then os.list(dir).filter(os.isDir(_)).sortBy(_.last) else Seq.empty
end Workspace

object Workspace:
  def default: Workspace =
    val home = sys.env.get("HOME").filter(_.startsWith("/")).fold(os.home)(os.Path(_))
    Workspace(home / "src")
