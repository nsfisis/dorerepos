package dorerepos
package commands

import caseapp.*
import caseapp.core.app.Command

abstract class BaseCommand[T](using core.parser.Parser[T], core.help.Help[T]) extends Command[T]:
  protected def workspace: Workspace = Workspace.default

  protected def execute(options: T, args: Seq[String]): Either[String, Unit]

  final override def run(options: T, args: RemainingArgs): Unit =
    execute(options, args.all).left.foreach: message =>
      System.err.println(s"${BuildConfig.ProgramName}: $message")
      exit(1)

  protected def noArgs(args: Seq[String]): Either[String, Unit] =
    Either.cond(args.isEmpty, (), s"$name takes no arguments")

  protected def singleArg(args: Seq[String], what: String): Either[String, String] =
    args match
      case Seq(arg) => Right(arg)
      case Seq()    => Left(s"missing argument: <$what>")
      case _        => Left(s"too many arguments: expected only <$what>")

  /** Resolves where a repository should go, and makes sure that nothing is there yet. */
  protected def resolveDestination(input: String): Either[String, (String, String, os.Path)] =
    for
      spec <- RepoSpec.parse(input)
      owner <- spec.owner.map(Right(_)).getOrElse(GitHub.currentUser())
      path = workspace.pathOf(owner, spec.name)
      _ <- Either.cond(!os.exists(path, followLinks = false), (), s"already exists: $path")
    yield (owner, spec.name, path)

  /** Runs `body` with the owner directory in place, and does not leave it behind empty. */
  protected def withOwnerDirectory(owner: String)(
      body: os.Path => Either[String, Unit]
  ): Either[String, Unit] =
    val dir = workspace.root / owner
    os.makeDir.all(dir)
    val result = body(dir)
    workspace.removeOwnerIfEmpty(owner)
    result
end BaseCommand
