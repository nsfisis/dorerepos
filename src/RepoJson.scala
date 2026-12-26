package dorerepos

import com.github.plokhotnyuk.jsoniter_scala.core.{JsonValueCodec, writeToString}
import com.github.plokhotnyuk.jsoniter_scala.macros.JsonCodecMaker

final case class RepoJson(owner: String, name: String, path: String)

object RepoJson:
  private given JsonValueCodec[Seq[RepoJson]] = JsonCodecMaker.make

  def render(repos: Seq[LocalRepo]): String =
    writeToString(repos.map(r => RepoJson(r.owner, r.name, r.path.toString)))
