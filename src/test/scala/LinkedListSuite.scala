class LinkedListSuite extends munit.FunSuite {
  test("create, append, head") {
    val ll = LLNil
    assert(None == ll.headOption)
    val appended = "hi" :: ll
    assert(appended.headOption == Some("hi"))
  }

  test("tail of empty list") {
    assert(LLNil.tail == LLNil)
  }

  test("tail of non-empty list") {
    assert(("hi" :: "bye" :: LLNil).tail == "bye" :: LLNil)
  }

  test("foldLeft") {
    val ll = "hi" :: "bye" :: LLNil
    val result = ll.foldLeft("")((acc, s) => acc + s)
    assert(result == "hibye")
  }

  test("foldLeft with empty list") {
    val ll = LLNil
    val result = ll.foldLeft("")((acc, s) => acc + s)
    assert(result == "")
  }
}
