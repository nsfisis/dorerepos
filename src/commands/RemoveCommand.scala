package dorerepos
package commands

import caseapp.*
import caseapp.core.complete.{Completer, CompletionItem}

@ArgsName("<name>")
@HelpMessage("Remove a local repository. The remote one is left untouched")
final case class RemoveOptions(
    @HelpMessage("Remove it even if it has uncommitted changes or unpushed commits")
    force: Boolean = false
)

object RemoveCommand extends BaseCommand[RemoveOptions]:
  override def name = "remove"

  override protected def execute(options: RemoveOptions, args: Seq[String]): Either[String, Unit] =
    for
      input <- singleArg(args, "name")
      spec <- RepoSpec.parse(input)
      repo <- workspace.find(spec)
      _ <- if options.force then Right(()) else ensureNothingIsLost(repo)
    yield
      workspace.remove(repo)
      System.err.println(s"Removed ${repo.path}")

  private def ensureNothingIsLost(repo: LocalRepo): Either[String, Unit] = Git
    .unsavedWork(repo.path)
    .flatMap: reasons =>
      Either.cond(
        reasons.isEmpty,
        (),
        s"${repo.fullName} has ${reasons.mkString(", ")}; use --force to remove it anyway"
      )

  override def completer: Completer[RemoveOptions] =
    new Completer.DefaultTo[RemoveOptions](super.completer) {
      override def argument(
          prefix: String,
          state: Option[RemoveOptions],
          args: RemainingArgs
      ): List[CompletionItem] =
        val repos = workspace.list()
        // Bare names are accepted too, but offering them up front would list everything twice.
        val bareNames = if prefix.isEmpty then Seq.empty else repos.map(_.name).distinct
        (repos.map(_.fullName) ++ bareNames).map(CompletionItem(_)).toList
    }
end RemoveCommand
