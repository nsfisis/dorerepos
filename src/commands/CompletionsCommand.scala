package dorerepos
package commands

import caseapp.*
import caseapp.core.complete.{Bash, Completer, CompletionItem, Zsh}

@ArgsName("<shell>")
@HelpMessage("Print a shell completion script (bash, fish or zsh)")
final case class CompletionsOptions()

object CompletionsCommand extends BaseCommand[CompletionsOptions]:
  override def name = "completions"

  private val Shells = List("bash", "fish", "zsh")

  override protected def execute(
      options: CompletionsOptions,
      args: Seq[String]
  ): Either[String, Unit] = singleArg(args, "shell").flatMap:
    case "bash" => Right(print(Bash.script(BuildConfig.ProgramName)))
    case "fish" => Right(print(fishScript(BuildConfig.ProgramName)))
    case "zsh"  => Right(print(Zsh.script(BuildConfig.ProgramName)))
    case other  => Left(s"unsupported shell: $other (expected ${Shells.mkString(", ")})")

  // Unlike the script that comes with case-app, this one passes -f, because no command takes a file.
  private def fishScript(program: String): String =
    s"""function __${program}_complete
       |    set -l tokens (commandline -xpc) (commandline -ct)
       |    $program complete fish-v1 (count $$tokens) $$tokens
       |end
       |complete -c $program -f -a '(__${program}_complete)'
       |""".stripMargin

  override def completer: Completer[CompletionsOptions] =
    new Completer.DefaultTo[CompletionsOptions](super.completer) {
      override def argument(
          prefix: String,
          state: Option[CompletionsOptions],
          args: RemainingArgs
      ): List[CompletionItem] = Shells.map(CompletionItem(_))
    }
end CompletionsCommand
