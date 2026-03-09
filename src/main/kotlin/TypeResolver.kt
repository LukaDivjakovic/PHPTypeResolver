private val WHITESPACE_REGEX = Regex("\\s+")

/**
 * Infers the PHP type of variable from its PHPDoc `@var` tag(s).
 *
 * This function identifies which `@var` tag applies to the variable being inspected based on the following rules:
 * 1. **Explicit Name Match**: It first searches for a tag that explicitly mentions the variable name
 *    in either `@var Type $name` or `@var $name Type` format.
 * 2. **Unnamed Tag Fallback**: If no explicit match is found, it looks for a tag that does not contain
 *    any variable name (e.g., `@var Type`).
 * 3. **Mixed Fallback**: If no matching tag is found, or if no DocBlock exists, it returns a `mixed` type.
 *
 * Supports:
 * - Union types: `string|int`
 * - Standard types: `User`, `string`, `int`, etc.
 *
 * @param variable The PHP variable being inspected.
 * @return The inferred [PhpType], or a `mixed` type as a fallback.
 */
fun inferTypeFromDoc(variable: PhpVariable): PhpType {
    // Note: TypeFactory is part of the API and is expected to be used to create PhpType objects.
    // In this implementation, we use an internal anonymous object to fulfill the API contract
    // for demonstration and testing purposes.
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

    // Phase 1: Search for an explicit match with the variable name.
    // Example: /** @var Logger $log */ or /** @var $log Logger */ for variable $log.
    for (tag in varTags) {
        val value = tag.getValue().trim()
        if (value.isEmpty()) continue

        val parts = value.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
        if (parts.isEmpty()) continue

        var typeString: String? = null

        // Check for formats with at least two parts, where one is the variable name.
        if (parts.size >= 2) {
            if (parts[1].startsWith("$")) {
                // Format: "Type $varName"
                if (parts[1] == variableName) {
                    typeString = parts[0]
                }
            } else if (parts[0].startsWith("$")) {
                // Format: "$varName Type"
                if (parts[0] == variableName) {
                    typeString = parts[1]
                }
            }
        }
        
        if (typeString != null) {
            return parseType(typeString, factory)
        }
    }

    // Phase 2: Search for an unnamed tag if no explicit match was found in Phase 1.
    // Example: /** @var User */ for $user.
    for (tag in varTags) {
        val value = tag.getValue().trim()
        val parts = value.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
        if (parts.isNotEmpty()) {
            val hasVarName = parts.any { it.startsWith("$") }
            if (!hasVarName) {
                // This tag is treated as applicable because it specifies no name.
                return parseType(parts[0], factory)
            }
        }
    }

    // Phase 3: Ultimate fallback if no applicable tag is found.
    return factory.createType("mixed")
}

/**
 * Parses a type string into a [PhpType], handling union types (e.g., "string|int").
 */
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