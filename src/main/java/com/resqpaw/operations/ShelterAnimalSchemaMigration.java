package com.resqpaw.operations;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class ShelterAnimalSchemaMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public ShelterAnimalSchemaMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbcTemplate.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_shelter_animals_microchip_id "
                + "ON shelter_animals (microchip_id) WHERE microchip_id IS NOT NULL");
    }
}
