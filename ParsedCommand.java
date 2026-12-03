package uk.aicompanion.core;

/** Result of parsing "Name, order" chat text. {@code group} is true for army/empire style addressees. */
public record ParsedCommand(String addressee, boolean group, String body, Intent intent) { }
