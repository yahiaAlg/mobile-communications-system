// ============================================
// SimCard.java
// ============================================

class SimCard {
    private final String phoneNumber;
    private boolean isActive;
    private double creditBalance;
    private static final double COST_PER_SECOND = 0.1;
    
    public SimCard(String phoneNumber, double initialCredit) {
        if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("Phone number cannot be null or empty");
        }
        if (initialCredit < 0) {
            throw new IllegalArgumentException("Initial credit cannot be negative");
        }
        this.phoneNumber = phoneNumber;
        this.creditBalance = initialCredit;
        this.isActive = false;
    }
    
    // Getters
    public String getPhoneNumber() { return phoneNumber; }
    public boolean isActive() { return isActive; }
    public double getCreditBalance() { return creditBalance; }
    
    public void activate() {
        this.isActive = true;
        System.out.println("SIM " + phoneNumber + " activated.");
    }
    
    public void deactivate() {
        this.isActive = false;
        System.out.println("SIM " + phoneNumber + " deactivated.");
    }
    
    public boolean hasCredit(double duration) {
        double requiredCredit = duration * COST_PER_SECOND;
        return creditBalance >= requiredCredit;
    }
    
    public boolean deductCredit(double duration) {
        double cost = duration * COST_PER_SECOND;
        if (creditBalance >= cost) {
            creditBalance -= cost;
            System.out.printf("Deducted %.2f credits. Remaining: %.2f\n", cost, creditBalance);
            return true;
        }
        return false;
    }
    
    public void addCredit(double amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Cannot add negative credit");
        }
        creditBalance += amount;
        System.out.printf("Added %.2f credits to %s. New balance: %.2f\n",
                        amount, phoneNumber, creditBalance);
    }
    
    @Override
    public String toString() {
        return String.format("SimCard[Number=%s, Active=%s, Credit=%.2f]",
                           phoneNumber, isActive, creditBalance);
    }
}