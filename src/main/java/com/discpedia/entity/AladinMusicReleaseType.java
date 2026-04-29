package com.discpedia.entity;

public enum AladinMusicReleaseType {
	LP,
	CD;

	public static AladinMusicReleaseType fromTitle(String title) {
		if (title != null && title.contains("LP")) {
			return LP;
		}
		return CD;
	}
}
