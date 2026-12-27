package dev.semisaint.unusualachievements.core;

import java.util.Objects;

public final class LocalizedText {
	private final String name;
	private final String description;
	private final String flavor;

	public LocalizedText(String name, String description, String flavor) {
		this.name = name;
		this.description = description;
		this.flavor = flavor;
	}

	public String name() {
		return name;
	}

	public String description() {
		return description;
	}

	public String flavor() {
		return flavor;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof LocalizedText)) return false;
		LocalizedText that = (LocalizedText) o;
		return Objects.equals(name, that.name) && Objects.equals(description, that.description) && Objects.equals(flavor, that.flavor);
	}

	@Override
	public int hashCode() {
		return Objects.hash(name, description, flavor);
	}
}
