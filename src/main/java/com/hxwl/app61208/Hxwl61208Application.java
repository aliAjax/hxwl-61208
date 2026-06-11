package com.hxwl.app61208;

import java.util.List;
import java.util.Map;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
public class Hxwl61208Application {
    public static void main(String[] args) {
        SpringApplication.run(Hxwl61208Application.class, args);
    }

    @RestController
    static class ArchiveController {
        private final JdbcTemplate jdbc;

        ArchiveController(JdbcTemplate jdbc) {
            this.jdbc = jdbc;
            this.jdbc.execute("""
                CREATE TABLE IF NOT EXISTS archives (
                    id IDENTITY PRIMARY KEY,
                    family_name VARCHAR(120) NOT NULL,
                    person_name VARCHAR(120) NOT NULL,
                    birth_year INT,
                    relation_note VARCHAR(500) DEFAULT '',
                    box_location VARCHAR(120) NOT NULL,
                    scan_url VARCHAR(500) DEFAULT '',
                    verified BOOLEAN NOT NULL DEFAULT FALSE
                )
                """);
        }

        @GetMapping("/health")
        Map<String, Object> health() {
            return Map.of("status", "ok", "port", 61208);
        }

        @PostMapping("/archives")
        Map<String, Object> create(@RequestBody ArchiveCreate body) {
            jdbc.update(
                """
                INSERT INTO archives
                (family_name, person_name, birth_year, relation_note, box_location, scan_url)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                body.familyName(), body.personName(), body.birthYear(), body.relationNote(), body.boxLocation(), body.scanUrl()
            );
            return jdbc.queryForMap("SELECT * FROM archives ORDER BY id DESC LIMIT 1");
        }

        @GetMapping("/archives")
        List<Map<String, Object>> list() {
            return jdbc.queryForList("SELECT * FROM archives ORDER BY family_name, birth_year, id");
        }

        @GetMapping("/archives/search")
        List<Map<String, Object>> search(@RequestParam String personName) {
            return jdbc.queryForList(
                "SELECT * FROM archives WHERE person_name LIKE ? ORDER BY family_name, birth_year",
                "%" + personName + "%"
            );
        }

        @GetMapping("/families/{familyName}/tree")
        List<Map<String, Object>> familyTree(@PathVariable String familyName) {
            return jdbc.queryForList(
                "SELECT * FROM archives WHERE family_name = ? ORDER BY birth_year, id",
                familyName
            );
        }

        @PatchMapping("/archives/{id}/verified")
        Map<String, Object> verify(@PathVariable long id, @RequestBody VerifiedUpdate body) {
            int changed = jdbc.update("UPDATE archives SET verified = ? WHERE id = ?", body.verified(), id);
            return Map.of("updated", changed, "id", id, "verified", body.verified());
        }
    }

    record ArchiveCreate(String familyName, String personName, Integer birthYear, String relationNote, String boxLocation, String scanUrl) {}
    record VerifiedUpdate(boolean verified) {}
}
