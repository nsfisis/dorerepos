package dorerepos

import caseapp.core.app.CommandsEntryPoint
import dorerepos.commands.{CloneCommand, CompletionsCommand, ListCommand, NewCommand, RemoveCommand}

object Main extends CommandsEntryPoint:
  override def progName = BuildConfig.ProgramName
  override def description = "Manage local repositories."

  override def enableCompleteCommand = true
  override def enableCompletionsCommand = true

  override def commands =
    Seq(NewCommand, RemoveCommand, ListCommand, CloneCommand, CompletionsCommand)
