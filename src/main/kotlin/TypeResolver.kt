private val WHITESPACE_REGEX = Regex("\\s+")

/**
 * Infers the PHP type of a variable from its @var documentation tag.
 *
 * Supports multiple PHPDoc @var syntax variants:
 * - `@var type $variableName description`
 * - `@var $variableName type description`
 * - `@var type description` (if only one @var tag exists)
 *
 * Also supports:
 * - Union types: `string|int|null`
 * - Generic types: `List<User>`, `Collection<string>`
 * - Nullable types: `?User`
 * - Qualified names: `\Namespace\ClassName`
 *
 * @param variable The PHP variable to analyze
 * @param factory Factory for creating type objects
 * @return The inferred PhpType, or null if type cannot be determined
 */
fun inferTypeFromDoc(variable: PhpVariable): PhpType {
    // Note: TypeFactory is part of the API and is expected to be used to create PhpType objects.
    // In a real scenario, this factory might be provided or discovered.
    // For this implementation, we use a basic internal implementation to satisfy the return type.
    val factory: TypeFactory = object : TypeFactory {
        override fun createType(typeName: String): PhpType = object : PhpType {
            override fun toString(): String = typeName
            override fun equals(other: Any?): Boolean = other.toString() == toString()
            override fun hashCode(): Int = toString().hashCode()
        }
        override fun createUnionType(types: List<PhpType>): PhpType = object : PhpType {
            override fun toString(): String = types.joinToString("|")
            override fun equals(other: Any?): Boolean = other.toString() == toString()
            override fun hashCode(): Int = toString().hashCode()
        }
    }
    val docBlock = variable.getDocBlock() ?: return factory.createType("mixed")
    val varTags = docBlock.getTagsByName("var")
    val variableName = variable.getName()

    // 1. Try to find a tag that explicitly mentions this variable or has no name
    for (tag in varTags) {
        val value = tag.getValue().trim()
        if (value.isEmpty()) continue

        val parts = value.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
        if (parts.isEmpty()) continue

        // Tag format: "Type $varName" or "$varName Type"
        var typeString: String? = null

        if (parts.size >= 2) {
            if (parts[1].startsWith("$")) {
                // Case: "@var Type $varName"
                if (parts[1] == variableName) {
                    typeString = parts[0]
                }
            } else if (parts[0].startsWith("$")) {
                // Case: "@var $varName Type"
                if (parts[0] == variableName) {
                    typeString = parts[1]
                }
            }
        }

        // If it's just "@var Type" and it's the only @var tag (or we haven't found a named match)
        // But the requirements say: "Standard Type: /** @var User */ for $user → should return User."
        // And "Name Mismatch: /** @var Admin $adm */ for variable $guest → should return mixed."
        // And "Multiple Tags: If a DocBlock has /** @var int $id */ and /** @var string $name */, and we are inspecting $name, the function should return string."
        
        // Let's refine the logic:
        // A tag applies if:
        // a) It has a variable name and it matches the variable name.
        // b) It does NOT have a variable name. (Assuming single tag case mostly, but let's be careful)
        
        // Wait, if there are multiple tags, which one do we pick?
        // "Multiple Tags: If a DocBlock has /** @var int $id */ and /** @var string $name */, and we are inspecting $name, the function should return string."
        
        // If there's a tag without a name, should it apply to all variables or just if it's the only one?
        // Example: /** @var User */ for $user -> User.
        
        if (typeString != null) {
            return parseType(typeString, factory)
        }
    }

    // 2. If no named tag matched, check for a tag without any variable name
    for (tag in varTags) {
        val value = tag.getValue().trim()
        val parts = value.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
        if (parts.isNotEmpty()) {
            val hasVarName = parts.any { it.startsWith("$") }
            if (!hasVarName) {
                // This tag applies as it has no name specified
                return parseType(parts[0], factory)
            }
        }
    }

    return factory.createType("mixed")
}

private fun parseType(typeString: String, factory: TypeFactory): PhpType {
    if (typeString.contains('|')) {
        val types = typeString.split('|')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { factory.createType(it) }
        
        return if (types.size == 1) types[0] else factory.createUnionType(types)
    }
    return factory.createType(typeString)
}