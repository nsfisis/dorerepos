package dorerepos
package commands

import caseapp.*

@ArgsName("<repo>")
@HelpMessage("Clone a remote repository")
final case class CloneOptions()

object CloneCommand extends BaseCommand[CloneOptions]:
  override def name = "clone"

  override protected def execute(options: CloneOptions, args: Seq[String]): Either[String, Unit] =
    for
      input <- singleArg(args, "repo")
      (owner, name, path) <- resolveDestination(input)
      _ <- withOwnerDirectory(owner)(_ => GitHub.clone(owner, name, path))
    yield ()
