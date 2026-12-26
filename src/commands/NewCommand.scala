package dorerepos
package commands

import caseapp.*

@ArgsName("<name>")
@HelpMessage("Create an empty remote repository and clone it")
final case class NewOptions(
    @HelpMessage("Make the repository public (default: private)")
    public: Boolean = false
)

object NewCommand extends BaseCommand[NewOptions]:
  override def name = "new"

  override protected def execute(options: NewOptions, args: Seq[String]): Either[String, Unit] =
    for
      input <- singleArg(args, "name")
      (owner, name, _) <- resolveDestination(input)
      _ <- withOwnerDirectory(owner)(GitHub.create(owner, name, options.public, _))
    yield ()
