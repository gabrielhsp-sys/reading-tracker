package br.edu.unifalmg.readingtracker.seed;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Loads the seed on the first run only: when the database is empty. */
@Component
public class SeedLoader implements CommandLineRunner {

    private final SeedService seed;

    public SeedLoader(SeedService seed) {
        this.seed = seed;
    }

    @Override
    public void run(String... args) {
        if (seed.isDatabaseEmpty()) {
            seed.load();
        }
    }
}
