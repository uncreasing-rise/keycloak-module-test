package org.example;

import org.jboss.logging.Logger;

/**
 * Minimal entry point for quick manual testing and demonstrations.
 */
public class Main {
    private static final Logger logger = Logger.getLogger(Main.class);

    public static void main(String[] args) {
        // Simple startup message for manual verification
        logger.info("Hello and welcome!");

        for (int i = 1; i <= 5; i++) {
            logger.debugf("i = %d", i);
        }
    }
}