interface PhpVariable {
    fun getDocBlock(): PhpDocBlock?
    fun getName(): String
}

interface PhpDocBlock {
    fun getTagsByName(tagName: String): List<DocTag>
}

interface DocTag {
    fun getValue(): String
}

interface PhpType

interface TypeFactory {
    fun createType(typeName: String): PhpType
    fun createUnionType(types: List<PhpType>): PhpType
}
