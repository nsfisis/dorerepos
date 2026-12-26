package dorerepos

class RepoJsonTest extends munit.FunSuite:
  test("render"):
    val repos = Seq(
      LocalRepo("a", "b", os.root / "a" / "b")
    )
    val expected = """[{"owner":"a","name":"b","path":"/a/b"}]"""
    assertEquals(RepoJson.render(repos), expected)
