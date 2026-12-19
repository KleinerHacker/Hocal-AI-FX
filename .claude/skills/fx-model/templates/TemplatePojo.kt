package org.pcsoft.app.hocal.model.template

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonPropertyOrder
import java.util.UUID

/** Everything holding parts, shared by the root and every part. Sealed, so a `when` over it is exhaustive. */
sealed interface TemplateContainer {
    /** Parts directly in this container. */
    var parts: MutableList<TemplatePart>
}

/**
 * The root object. Fields are `var` with a default, so the property model can bind them by name.
 *
 * @property header A nested object with a property model of its own.
 * @property parts Entries with property models of their own.
 */
@JsonPropertyOrder("header", "parts")
data class Template @JsonCreator constructor(
    @JsonProperty("header", required = true) var header: TemplatePart = TemplatePart(),
    @JsonProperty("parts", required = true) override var parts: MutableList<TemplatePart> = mutableListOf(),
) : TemplateContainer

/**
 * A part with one field of every kind a property model can register.
 *
 * @property id A value without a property model of its own.
 * @property name A text.
 * @property count A whole number.
 * @property active A truth value.
 * @property tags A list whose entries have no property model.
 * @property parts Nested parts; the type contains itself.
 */
@JsonPropertyOrder("id", "name", "count", "active", "tags", "parts")
data class TemplatePart @JsonCreator constructor(
    @JsonProperty("id", required = true) var id: UUID = UUID.randomUUID(),
    @JsonProperty("name", required = true) var name: String = "",
    @JsonProperty("count", required = true) var count: Int = 0,
    @JsonProperty("active", required = true) var active: Boolean = false,
    @JsonProperty("tags", required = true) var tags: MutableList<String> = mutableListOf(),
    @JsonProperty("parts", required = true) override var parts: MutableList<TemplatePart> = mutableListOf(),
) : TemplateContainer
