package dorerepos

/** Thin wrapper around the `gh` command. */
object GitHub:
  def currentUser(): Either[String, String] =
    val result = os.call(
      Seq("gh", "api", "user", "--jq", ".login"),
      check = false,
      stderr = os.Inherit
    )
    if result.exitCode == 0 then Right(result.out.trim())
    else Left("could not determine your user name")

  /** Creates an empty repository on GitHub and clones it into `root`. */
  def create(owner: String, name: String, public: Boolean, root: os.Path): Either[String, Unit] =
    val visibility = if public then "--public" else "--private"
    gh(root, "repo", "create", s"$owner/$name", visibility, "--clone")

  def clone(owner: String, name: String, dest: os.Path): Either[String, Unit] =
    gh(dest / os.up, "repo", "clone", s"$owner/$name", dest.toString)

  private def gh(cwd: os.Path, args: String*): Either[String, Unit] =
    val result = os.call(
      Seq("gh") ++ args,
      cwd = cwd,
      check = false,
      stdin = os.Inherit,
      stdout = os.Inherit,
      stderr = os.Inherit
    )
    if result.exitCode == 0 then Right(())
    else Left(s"gh ${args.take(2).mkString(" ")} failed")
end GitHub
