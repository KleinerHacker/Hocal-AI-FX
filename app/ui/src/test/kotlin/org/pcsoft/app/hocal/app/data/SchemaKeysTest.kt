/*
 * Copyright (c) KleinerHacker alias Pfeiffer C Soft 2026-2027.
 * This work is licensed under the Apache License, Version 2.0.
 * You may not use this file except in compliance with the License.
 * You may obtain a copy of the License at:
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, this software is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and limitations.
 */

package org.pcsoft.app.hocal.app.data

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonProperty
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tools.jackson.databind.JsonNode
import tools.jackson.dataformat.yaml.YAMLMapper
import java.lang.reflect.Executable
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.WildcardType

/**
 * Keeps the JSON Schemas and the data classes of the YAML files of the application in step: both have to name exactly the
 * same keys, on every level.
 */
class SchemaKeysTest {

    /** The keys of `settings.yaml` are those of its data classes. */
    @Test
    fun settingsSchemaNamesTheKeysOfTheDataClasses() {
        assertEquals(classKeys(SettingsDocument::class.java), schemaKeys("settings.schema.json"))
    }

    /** The keys of `status.yaml` are those of its data classes. */
    @Test
    fun statusSchemaNamesTheKeysOfTheDataClasses() {
        assertEquals(classKeys(StatusDocument::class.java), schemaKeys("status.schema.json"))
    }

    /** The keys of a project template file are those of its data classes, translations and folders included. */
    @Test
    fun templateSchemaNamesTheKeysOfTheDataClasses() {
        assertEquals(classKeys(ProjectTemplate::class.java), schemaKeys("project-template.schema.json"))
    }

    // The keys Jackson reads into the class and into the data classes of its fields, a map level written as "*".
    private fun classKeys(type: Class<*>, prefix: String = "", seen: Set<Class<*>> = emptySet()): Set<String> {
        // With defaults for all parameters Kotlin adds an empty constructor that carries the annotation too.
        val creator: Executable = (type.declaredConstructors.asList<Executable>() + type.declaredMethods)
            .filter { it.isAnnotationPresent(JsonCreator::class.java) }
            .maxBy { it.parameterCount }
        return creator.parameters.flatMapTo(sortedSetOf()) { parameter ->
            val key = prefix + parameter.getAnnotation(JsonProperty::class.java).value
            setOf(key) + nestedKeys(parameter.parameterizedType, key, seen + type)
        }
    }

    private fun nestedKeys(type: Type, key: String, seen: Set<Class<*>>): Set<String> = when {
        type is WildcardType -> nestedKeys(type.upperBounds.first(), key, seen)
        type is ParameterizedType && type.rawType == Map::class.java ->
            nestedKeys(type.actualTypeArguments[1], "$key.*", seen)

        type is ParameterizedType -> nestedKeys(type.actualTypeArguments.first(), key, seen)
        type is Class<*> && type.packageName == javaClass.packageName && type !in seen -> classKeys(type, "$key.", seen)
        else -> emptySet()
    }

    // The keys the schema names, in the same notation; a definition that refers to itself is followed once.
    private fun schemaKeys(schemaName: String): Set<String> {
        val stream = requireNotNull(javaClass.getResourceAsStream("/org/pcsoft/app/hocal/app/data/$schemaName"))
        val root = stream.use { YAMLMapper().readTree(it) }

        fun keys(node: JsonNode, prefix: String, seen: Set<String>): Set<String> {
            node.get("\$ref")?.stringValue()?.let { reference ->
                if (reference in seen) return emptySet()
                return keys(root.at(reference.removePrefix("#")), prefix, seen + reference)
            }
            val result = sortedSetOf<String>()
            node.get("properties")?.properties()?.forEach { (name, child) ->
                result += prefix + name
                result += keys(child, "$prefix$name.", seen)
            }
            node.get("additionalProperties")?.takeIf { it.isObject }?.let { result += keys(it, "$prefix*.", seen) }
            node.get("items")?.let { result += keys(it, prefix, seen) }
            return result
        }

        return keys(root, "", emptySet())
    }
}
