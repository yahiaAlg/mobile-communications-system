// ============================================
// Antenna.java
// ============================================

class Antenna {
    private final String antennaId;
    private Point2D position;
    private double coverageRadius;
    private final int maxCapacity;
    private int activeCallsCount;
    
    public Antenna(String antennaId, double x, double y, double coverageRadius, int maxCapacity) {
        if (antennaId == null || antennaId.trim().isEmpty()) {
            throw new IllegalArgumentException("Antenna ID cannot be null or empty");
        }
        if (coverageRadius <= 0) {
            throw new IllegalArgumentException("Coverage radius must be positive");
        }
        if (maxCapacity <= 0) {
            throw new IllegalArgumentException("Max capacity must be positive");
        }
        this.antennaId = antennaId;
        this.position = new Point2D(x, y);
        this.coverageRadius = coverageRadius;
        this.maxCapacity = maxCapacity;
        this.activeCallsCount = 0;
    }
    
    // Getters
    public String getAntennaId() { return antennaId; }
    public Point2D getPosition() { return position; }
    public double getCoverageRadius() { return coverageRadius; }
    public int getMaxCapacity() { return maxCapacity; }
    public int getActiveCallsCount() { return activeCallsCount; }
    
    public void setCoverageRadius(double coverageRadius) {
        if (coverageRadius <= 0) {
            throw new IllegalArgumentException("Coverage radius must be positive");
        }
        this.coverageRadius = coverageRadius;
    }
    
    public boolean isInRange(double x, double y) {
        double distance = getDistance(x, y);
        return distance <= coverageRadius;
    }
    
    public boolean isInRange(Point2D point) {
        return isInRange(point.getX(), point.getY());
    }
    
    public double getDistance(double x, double y) {
        return position.distanceTo(x, y);
    }
    
    public double getDistance(Point2D point) {
        return position.distanceTo(point);
    }
    
    public boolean canAcceptNewCall() {
        return activeCallsCount < maxCapacity;
    }
    
    public synchronized boolean incrementActiveCalls() {
        if (canAcceptNewCall()) {
            activeCallsCount++;
            System.out.printf("Antenna %s: Active calls %d/%d\n",
                            antennaId, activeCallsCount, maxCapacity);
            return true;
        }
        System.out.printf("Antenna %s: At full capacity (%d/%d)\n",
                        antennaId, activeCallsCount, maxCapacity);
        return false;
    }
    
    public synchronized boolean decrementActiveCalls() {
        if (activeCallsCount > 0) {
            activeCallsCount--;
            System.out.printf("Antenna %s: Active calls %d/%d\n",
                            antennaId, activeCallsCount, maxCapacity);
            return true;
        }
        System.out.println("Warning: Attempted to decrement when count is 0");
        return false;
    }
    
    public boolean hasOverlappingCoverage(Antenna other) {
        double distanceBetween = this.position.distanceTo(other.position);
        double combinedRadius = this.coverageRadius + other.coverageRadius;
        return distanceBetween <= combinedRadius;
    }
    
    @Override
    public String toString() {
        return String.format("Antenna[ID=%s, Pos=%s, Radius=%.2f, Calls=%d/%d]",
                           antennaId, position, coverageRadius, activeCallsCount, maxCapacity);
    }
}