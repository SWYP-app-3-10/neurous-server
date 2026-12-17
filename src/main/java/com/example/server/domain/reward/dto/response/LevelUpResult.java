package com.example.server.domain.reward.dto.response;

import com.example.server.domain.user.entity.vo.CharacterLevel;

public record LevelUpResult(
        CharacterLevel previousLevel,
        CharacterLevel newLevel,
        String characterName,
        String profileUrl,
        String characterVideoUrl
) {
    public static LevelUpResult of(CharacterLevel previousLevel, CharacterLevel newLevel,
                                   String profileUrl, String characterVideoUrl) {
        return new LevelUpResult(
                previousLevel,
                newLevel,
                newLevel.getCharacterName(),
                profileUrl,
                characterVideoUrl
        );
    }
}