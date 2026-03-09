import kotlin.test.Test
import kotlin.test.assertEquals

class TypeResolverTest {

    class MockVariable(val _name: String, val _docBlock: PhpDocBlock?) : PhpVariable {
        override fun getDocBlock(): PhpDocBlock? = _docBlock
        override fun getName(): String = _name
    }

    data class MockDocBlock(val tags: Map<String, List<DocTag>>) : PhpDocBlock {
        override fun getTagsByName(tagName: String): List<DocTag> = tags[tagName] ?: emptyList()
    }

    class MockDocTag(val _value: String) : DocTag {
        override fun getValue(): String = _value
    }

    @Test
    fun `test example standard type`() {
        // Standard Type: /** @var User */ for $user -> should return User.
        // Verifies fallback to the unnamed tag when no explicit name is mentioned.
        val variable = MockVariable($$"$user", MockDocBlock(mapOf("var" to listOf(MockDocTag("User")))))
        val type = inferTypeFromDoc(variable)
        assertEquals("User", type.toString())
    }

    @Test
    fun `test example union type`() {
        // Union Type: /** @var string|int */ for $id -> should return a UnionType of string and int.
        // Verifies union type parsing in unnamed tags.
        val variable = MockVariable($$"$id", MockDocBlock(mapOf("var" to listOf(MockDocTag("string|int")))))
        val type = inferTypeFromDoc(variable)
        assertEquals("string|int", type.toString())
    }

    @Test
    fun `test example named tag`() {
        // Named Tag: /** @var Logger $log */ for variable $log -> should return Logger.
        // Verifies explicit name matching (Phase 1).
        val variable = MockVariable($$"$log", MockDocBlock(mapOf("var" to listOf(MockDocTag($$"Logger $log")))))
        val type = inferTypeFromDoc(variable)
        assertEquals("Logger", type.toString())
    }

    @Test
    fun `test example name mismatch`() {
        // Name Mismatch: /** @var Admin $adm */ for variable $guest -> should return mixed.
        // Verifies that a tag with a different name is ignored and doesn't leak into Phase 2.
        val variable = MockVariable($$"$guest", MockDocBlock(mapOf("var" to listOf(MockDocTag($$"Admin $adm")))))
        val type = inferTypeFromDoc(variable)
        assertEquals("mixed", type.toString())
    }

    @Test
    fun `test example multiple tags`() {
        // Multiple Tags: If a DocBlock has /** @var int $id */ and /** @var string $name */, 
        // and we are inspecting $name, the function should return string.
        // Verifies that it scans all tags for an explicit match.
        val tags = listOf(
            MockDocTag($$"int $id"),
            MockDocTag($$"string $name")
        )
        val variable = MockVariable($$"$name", MockDocBlock(mapOf("var" to tags)))
        val type = inferTypeFromDoc(variable)
        assertEquals("string", type.toString())
    }

    @Test
    fun `test example fallback`() {
        // Fallback: If no DocBlock exists or no matching tag is found, return mixed.
        val variable = MockVariable($$"$any", null)
        val type = inferTypeFromDoc(variable)
        assertEquals("mixed", type.toString())
    }

    @Test
    fun `test matching tag is not the first tag`() {
        // Verifies that Phase 1 scans all tags before moving to Phase 2.
        val tags = listOf(
            MockDocTag($$"OtherType $other"),
            MockDocTag($$"TargetType $target")
        )
        val variable = MockVariable($$"$target", MockDocBlock(mapOf("var" to tags)))
        val type = inferTypeFromDoc(variable)
        assertEquals("TargetType", type.toString())
    }

    @Test
    fun `test tag with variable name first then type`() {
        // PHPDoc @var syntax can also be "@var $variableName type"
        // Verifies support for the less commonly named format.
        val variable = MockVariable($$"$user", MockDocBlock(mapOf("var" to listOf(MockDocTag($$"$user User")))))
        val type = inferTypeFromDoc(variable)
        assertEquals("User", type.toString())
    }

    @Test
    fun `test unnamed tag with description`() {
        // Verifies that descriptions are ignored in unnamed tags.
        val variable = MockVariable($$"$user", MockDocBlock(mapOf("var" to listOf(MockDocTag("User The application user")))))
        val type = inferTypeFromDoc(variable)
        assertEquals("User", type.toString())
    }

    @Test
    fun `test mixed unnamed and named tags`() {
        // Verifies priority: Phase 1 (named) vs. Phase 2 (unnamed).
        // If an explicit match is found later, it should still win over an earlier unnamed tag.
        val tags = listOf(
            MockDocTag("GlobalType"),
            MockDocTag($$"SpecificType $target")
        )
        val variable = MockVariable($$"$target", MockDocBlock(mapOf("var" to tags)))
        val type = inferTypeFromDoc(variable)
        assertEquals("SpecificType", type.toString())
    }

    @Test
    fun `test malformed tag`() {
        // Verifies handling of empty or malformed tags.
        val tags = listOf(
            MockDocTag(""),
            MockDocTag("   "),
            MockDocTag($$"$onlyVar"),
            MockDocTag($$"ValidType $target")
        )
        val variable = MockVariable($$"$target", MockDocBlock(mapOf("var" to tags)))
        val type = inferTypeFromDoc(variable)
        assertEquals("ValidType", type.toString())
    }

    @Test
    fun `test multiple unnamed tags`() {
        // If there are multiple unnamed tags, the first one encountered should apply.
        val tags = listOf(
            MockDocTag("FirstType"),
            MockDocTag("SecondType")
        )
        val variable = MockVariable($$"$any", MockDocBlock(mapOf("var" to tags)))
        val type = inferTypeFromDoc(variable)
        assertEquals("FirstType", type.toString())
    }
}
