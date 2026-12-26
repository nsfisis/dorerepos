package dorerepos

class RepoSpecTest extends munit.FunSuite:
  test("accepts names and GitHub URLs"):
    assertEquals(RepoSpec.parse("foo"), Right(RepoSpec(None, "foo")))
    val expected = Right(RepoSpec(Some("nsfisis"), "dorerepos"))
    List(
      "nsfisis/dorerepos",
      "https://github.com/nsfisis/dorerepos",
      "https://github.com/nsfisis/dorerepos/",
      "https://github.com/nsfisis/dorerepos.git",
      "git@github.com:nsfisis/dorerepos.git",
      "ssh://git@github.com/nsfisis/dorerepos.git"
    ).foreach(input => assertEquals(RepoSpec.parse(input), expected, input))

  test("rejects anything that could escape the workspace"):
    List("", ".", "..", "a/..", "../a", "/a", "a/", "a/b/c", "--foo", "https://example.com/a/b")
      .foreach(input => assert(RepoSpec.parse(input).isLeft, input))
