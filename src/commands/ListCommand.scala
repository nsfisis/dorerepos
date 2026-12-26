package dorerepos
package commands

import caseapp.*
import caseapp.core.argparser.{ArgParser, SimpleArgParser}
import caseapp.core.complete.{Completer, CompletionItem}
import caseapp.core.{Arg, Error}

enum ListFormat(val name: String):
  case Text extends ListFormat("text")
  case Json extends ListFormat("json")

object ListFormat:
  given ArgParser[ListFormat] = SimpleArgParser.from("text|json"): s =>
    values.find(_.name == s).toRight(Error.Other(s"unknown format: $s (expected text or json)"))

@HelpMessage("List local repositories")
final case class ListOptions(
    @HelpMessage("Output format: text (default) or json")
    @ValueDescription("text|json")
    format: ListFormat = ListFormat.Text
)

object ListCommand extends BaseCommand[ListOptions]:
  override def name = "list"

  override protected def execute(options: ListOptions, args: Seq[String]): Either[String, Unit] =
    for _ <- noArgs(args)
    yield print(options.format match
      case ListFormat.Text => workspace.list().map(_.fullName + "\n").mkString
      case ListFormat.Json => RepoJson.render(workspace.list()) + "\n")

  override def completer: Completer[ListOptions] =
    super.completer.completeOptionValue: (arg: Arg, _, _, _) =>
      Option.when(arg.name.name == "format")(
        ListFormat.values.toList.map(f => CompletionItem(f.name))
      )
