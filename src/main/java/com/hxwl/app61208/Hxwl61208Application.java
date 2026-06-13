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

    @RestController
    static class ArchiveBoxController {
        private final JdbcTemplate jdbc;

        ArchiveBoxController(JdbcTemplate jdbc) {
            this.jdbc = jdbc;
            this.jdbc.execute("""
                CREATE TABLE IF NOT EXISTS archive_boxes (
                    id IDENTITY PRIMARY KEY,
                    box_code VARCHAR(120) NOT NULL,
                    family_name VARCHAR(120) NOT NULL,
                    location VARCHAR(200) NOT NULL,
                    description VARCHAR(500) DEFAULT ''
                )
                """);
        }

        @PostMapping("/archive-boxes")
        Map<String, Object> create(@RequestBody ArchiveBoxCreate body) {
            jdbc.update(
                """
                INSERT INTO archive_boxes
                (box_code, family_name, location, description)
                VALUES (?, ?, ?, ?)
                """,
                body.boxCode(), body.familyName(), body.location(), body.description()
            );
            Map<String, Object> box = jdbc.queryForMap("SELECT * FROM archive_boxes ORDER BY id DESC LIMIT 1");
            int count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM archives WHERE box_location = ?",
                Integer.class,
                box.get("box_code")
            );
            box.put("archive_count", count);
            return box;
        }

        @GetMapping("/archive-boxes")
        List<Map<String, Object>> list(
                @RequestParam(required = false) String familyName,
                @RequestParam(required = false) String location) {
            StringBuilder sql = new StringBuilder(
                "SELECT b.*, (SELECT COUNT(*) FROM archives a WHERE a.box_location = b.box_code) AS archive_count " +
                "FROM archive_boxes b WHERE 1=1"
            );
            java.util.ArrayList<Object> params = new java.util.ArrayList<>();
            if (familyName != null && !familyName.isEmpty()) {
                sql.append(" AND b.family_name = ?");
                params.add(familyName);
            }
            if (location != null && !location.isEmpty()) {
                sql.append(" AND b.location LIKE ?");
                params.add("%" + location + "%");
            }
            sql.append(" ORDER BY b.family_name, b.box_code, b.id");
            return jdbc.queryForList(sql.toString(), params.toArray());
        }
    }

    record ArchiveCreate(String familyName, String personName, Integer birthYear, String relationNote, String boxLocation, String scanUrl) {}
    record VerifiedUpdate(boolean verified) {}
    record ArchiveBoxCreate(String boxCode, String familyName, String location, String description) {}
}
