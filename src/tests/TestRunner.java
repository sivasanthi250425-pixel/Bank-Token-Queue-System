package tests;

/** Runs all available tests without JUnit or build tools. */
public class TestRunner {
    public static void main(String[] args) {
        System.out.println("Bank Token Queue System - Test Runner");
        boolean queueOk = QueueTest.run();
        boolean integrationOk = IntegrationTest.run();
        System.out.println("-------------------------------------");
        if (queueOk && integrationOk) {
            System.out.println("ALL AVAILABLE TESTS PASSED");
        } else {
            System.out.println("SOME TESTS FAILED");
            System.exit(1);
        }
    }
}
