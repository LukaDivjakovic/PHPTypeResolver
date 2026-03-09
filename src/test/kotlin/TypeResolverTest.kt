import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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

    class MockPhpType(val name: String) : PhpType {
        override fun toString(): String = name
        override fun equals(other: Any?): Boolean = other is MockPhpType && other.name == name
        override fun hashCode(): Int = name.hashCode()
    }

    class MockUnionType(val types: List<PhpType>) : PhpType {
        override fun toString(): String = types.joinToString("|")
        override fun equals(other: Any?): Boolean = other is MockUnionType && other.types == types
        override fun hashCode(): Int = types.hashCode()
    }

    class MockTypeFactory : TypeFactory {
        override fun createType(typeName: String): PhpType = MockPhpType(typeName)
        override fun createUnionType(types: List<PhpType>): PhpType = MockUnionType(types)
    }

    private val factory = MockTypeFactory()

    @Test
    fun `test example standard type`() {
        // Standard Type: /** @var User */ for $user → should return User.
        val variable = MockVariable("\$user", MockDocBlock(mapOf("var" to listOf(MockDocTag("User")))))
        val type = inferTypeFromDoc(variable)
        assertEquals("User", type.toString())
    }

    @Test
    fun `test example union type`() {
        // Union Type: /** @var string|int */ for $id → should return a UnionType of string and int.
        val variable = MockVariable("\$id", MockDocBlock(mapOf("var" to listOf(MockDocTag("string|int")))))
        val type = inferTypeFromDoc(variable)
        assertEquals("string|int", type.toString())
    }

    @Test
    fun `test example named tag`() {
        // Named Tag: /** @var Logger $log */ for variable $log → should return Logger.
        val variable = MockVariable("\$log", MockDocBlock(mapOf("var" to listOf(MockDocTag("Logger \$log")))))
        val type = inferTypeFromDoc(variable)
        assertEquals("Logger", type.toString())
    }

    @Test
    fun `test example name mismatch`() {
        // Name Mismatch: /** @var Admin $adm */ for variable $guest → should return mixed.
        val variable = MockVariable("\$guest", MockDocBlock(mapOf("var" to listOf(MockDocTag("Admin \$adm")))))
        val type = inferTypeFromDoc(variable)
        assertEquals("mixed", type.toString())
    }

    @Test
    fun `test example multiple tags`() {
        // Multiple Tags: If a DocBlock has /** @var int $id */ and /** @var string $name */, 
        // and we are inspecting $name, the function should return string.
        val tags = listOf(
            MockDocTag("int \$id"),
            MockDocTag("string \$name")
        )
        val variable = MockVariable("\$name", MockDocBlock(mapOf("var" to tags)))
        val type = inferTypeFromDoc(variable)
        assertEquals("string", type.toString())
    }

    @Test
    fun `test example fallback`() {
        // Fallback: If no DocBlock exists or no matching tag is found, return mixed.
        val variable = MockVariable("\$any", null)
        val type = inferTypeFromDoc(variable)
        assertEquals("mixed", type.toString())
    }

    @Test
    fun `test matching tag is not the first tag`() {
        val tags = listOf(
            MockDocTag("OtherType \$other"),
            MockDocTag("TargetType \$target")
        )
        val variable = MockVariable("\$target", MockDocBlock(mapOf("var" to tags)))
        val type = inferTypeFromDoc(variable)
        assertEquals("TargetType", type.toString())
    }

    @Test
    fun `test tag with variable name first then type`() {
        // PHPDoc @var syntax can also be "@var $variableName type"
        val variable = MockVariable("\$user", MockDocBlock(mapOf("var" to listOf(MockDocTag("\$user User")))))
        val type = inferTypeFromDoc(variable)
        assertEquals("User", type.toString())
    }
}
