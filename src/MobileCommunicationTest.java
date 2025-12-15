// ============================================
// Main Test Program
// ============================================

public class MobileCommunicationTest {
    public static void main(String[] args) {
        System.out.println("=================================");
        System.out.println("MOBILE COMMUNICATION SYSTEM TEST");
        System.out.println("=================================\n");
        
        Network network = setupNetwork();
        Phone phone1 = setupPhone1();
        Phone phone2 = setupPhone2();
        
        testScenario1_SuccessfulCall(phone1, phone2, network);
        testScenario2_LowBattery(phone1, phone2, network);
        testScenario3_InsufficientCredit(phone1, phone2, network);
        testScenario4_OutOfCoverage(phone1, phone2, network);
        testScenario5_MovingCall(phone1, phone2, network);
        testScenario6_IsolatedAntenna(network);
    }
    
    private static Network setupNetwork() {
        System.out.println("--- Setting Up Network ---");
        Network network = new Network("MobileNet");
        
        Antenna antenna1 = new Antenna("A1", 0, 0, 50, 5);
        Antenna antenna2 = new Antenna("A2", 60, 0, 50, 3);
        Antenna antenna3 = new Antenna("A3", 120, 0, 50, 5);
        
        network.addAntenna(antenna1);
        network.addAntenna(antenna2);
        network.addAntenna(antenna3);
        
        System.out.println(network);
        return network;
    }
    
    private static Phone setupPhone1() {
        System.out.println("--- Setting Up Phone 1 ---");
        Phone phone1 = new Phone("P1", 80, 10, 10);
        SimCard sim1 = new SimCard("1234567890", 50.0);
        sim1.activate();
        phone1.installSimCard(sim1);
        System.out.println(phone1 + "\n");
        return phone1;
    }
    
    private static Phone setupPhone2() {
        System.out.println("--- Setting Up Phone 2 ---");
        Phone phone2 = new Phone("P2", 90, 70, 10);
        SimCard sim2 = new SimCard("0987654321", 30.0);
        sim2.activate();
        phone2.installSimCard(sim2);
        System.out.println(phone2 + "\n");
        return phone2;
    }
    
    private static void testScenario1_SuccessfulCall(Phone p1, Phone p2, Network net) {
        System.out.println("\n========================================");
        System.out.println("TEST 1: Successful Stationary Call");
        System.out.println("========================================");
        boolean success = p1.makeCall(p2, net, 10);
        System.out.println("Result: " + (success ? "✓ SUCCESS" : "✗ FAILED"));
    }
    
    private static void testScenario2_LowBattery(Phone p1, Phone p2, Network net) {
        System.out.println("\n========================================");
        System.out.println("TEST 2: Low Battery");
        System.out.println("========================================");
        double originalBattery = p1.getBatteryLevel();
        p1.setBatteryLevel(5);
        boolean success = p1.makeCall(p2, net, 10);
        System.out.println("Result: " + (!success ? "✓ CORRECTLY FAILED" : "✗ UNEXPECTED SUCCESS"));
        p1.setBatteryLevel(originalBattery);
    }
    
    private static void testScenario3_InsufficientCredit(Phone p1, Phone p2, Network net) {
        System.out.println("\n========================================");
        System.out.println("TEST 3: Insufficient Credit");
        System.out.println("========================================");
        p1.getSimCard().deductCredit(p1.getSimCard().getCreditBalance() - 0.5);
        boolean success = p1.makeCall(p2, net, 10);
        System.out.println("Result: " + (!success ? "✓ CORRECTLY FAILED" : "✗ UNEXPECTED SUCCESS"));
        p1.getSimCard().addCredit(50);
    }
    
    private static void testScenario4_OutOfCoverage(Phone p1, Phone p2, Network net) {
        System.out.println("\n========================================");
        System.out.println("TEST 4: Out of Coverage");
        System.out.println("========================================");
        Point2D originalPos = new Point2D(p1.getPosition().getX(), p1.getPosition().getY());
        p1.moveTo(500, 500);
        boolean success = p1.makeCall(p2, net, 10);
        System.out.println("Result: " + (!success ? "✓ CORRECTLY FAILED" : "✗ UNEXPECTED SUCCESS"));
        p1.moveTo(originalPos.getX(), originalPos.getY());
    }
    
    private static void testScenario5_MovingCall(Phone p1, Phone p2, Network net) {
        System.out.println("\n========================================");
        System.out.println("TEST 5: Moving Call");
        System.out.println("========================================");
        
        Point2D[] pathInCoverage = {
            new Point2D(15, 10),
            new Point2D(20, 10),
            new Point2D(25, 10),
            new Point2D(30, 10)
        };
        
        System.out.println("5A: Moving within coverage");
        boolean success1 = p1.makeMovingCall(p2, net, pathInCoverage);
        System.out.println("Result: " + (success1 ? "✓ SUCCESS" : "✗ FAILED"));
        
        p1.moveTo(10, 10);
        
        Point2D[] pathOutOfCoverage = {
            new Point2D(15, 10),
            new Point2D(20, 10),
            new Point2D(100, 100),
            new Point2D(105, 105)
        };
        
        System.out.println("\n5B: Moving out of coverage");
        boolean success2 = p1.makeMovingCall(p2, net, pathOutOfCoverage);
        System.out.println("Result: " + (!success2 ? "✓ CORRECTLY DROPPED" : "✗ UNEXPECTED SUCCESS"));
        
        p1.moveTo(10, 10);
    }
    
    private static void testScenario6_IsolatedAntenna(Network net) {
        System.out.println("\n========================================");
        System.out.println("TEST 6: Isolated Antenna Rejection");
        System.out.println("========================================");
        
        Antenna isolated = new Antenna("A-ISOLATED", 500, 500, 30, 5);
        boolean added = net.addAntenna(isolated);
        System.out.println("Result: " + (!added ? "✓ CORRECTLY REJECTED" : "✗ UNEXPECTED SUCCESS"));
    }
}