package com.dalia.ProjetoDalia.builders;

import com.dalia.ProjetoDalia.Model.DTOS.Users.SearchDTO;

import java.time.LocalDate;

public class BuilderSearch {
    private int age = 20;
    private boolean regularMenstruation = false;
    private boolean useContraceptive = false;
    private LocalDate lastMenstruationDay = LocalDate.of(2026,11,02);
    private int cycleDuration = 28;

    private BuilderSearch() {}

    public static BuilderSearch umaPesquisa(){
        return new BuilderSearch();
    }

    public SearchDTO buildDTO(){
        return new SearchDTO(
                age,
                regularMenstruation,
                useContraceptive,
                null,
                lastMenstruationDay,
                cycleDuration,
                null,
                null,
                0,
                0
        );
    }
}
