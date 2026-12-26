package dorerepos

/** A repository as typed by the user: `repo`, `owner/repo`, or a GitHub URL. */
final case class RepoSpec(owner: Option[String], name: String)

object RepoSpec:
  private val Prefixes = List(
    "https://github.com/",
    "http://github.com/",
    "ssh://git@github.com/",
    "git@github.com:",
    "github.com/"
  )

  def parse(input: String): Either[String, RepoSpec] =
    val path = Prefixes.find(input.startsWith) match
      case Some(prefix) => input.stripPrefix(prefix).stripSuffix("/").stripSuffix(".git")
      case None         => input
    path.split("/", -1).toList match
      case List(name) if isValidSegment(name) => Right(RepoSpec(None, name))
      case List(owner, name) if isValidSegment(owner) && isValidSegment(name) =>
        Right(RepoSpec(Some(owner), name))
      case _ => Left(s"invalid repository name: $input")

  // Segments become path components, so "." and ".." must never get through.
  private def isValidSegment(s: String): Boolean =
    s.matches("[A-Za-z0-9._-]+") && s != "." && s != ".." && !s.startsWith("-")
end RepoSpec
