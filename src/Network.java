// ============================================
// Network.java
// ============================================

import java.util.ArrayList;
import java.util.List;

class Network {
    private final String networkName;
    private List<Antenna> antennas;
    
    public Network(String networkName) {
        if (networkName == null || networkName.trim().isEmpty()) {
            throw new IllegalArgumentException("Network name cannot be null or empty");
        }
        this.networkName = networkName;
        this.antennas = new ArrayList<>();
    }
    
    public String getNetworkName() { return networkName; }
    public List<Antenna> getAntennas() { return new ArrayList<>(antennas); }
    public int getAntennaCount() { return antennas.size(); }
    
    public boolean addAntenna(Antenna antenna) {
        if (antenna == null) {
            throw new IllegalArgumentException("Antenna cannot be null");
        }
        
        if (antennas.isEmpty()) {
            antennas.add(antenna);
            System.out.printf("Added first antenna %s to network %s\n",
                            antenna.getAntennaId(), networkName);
            return true;
        }
        
        boolean hasOverlap = false;
        for (Antenna existingAntenna : antennas) {
            if (antenna.hasOverlappingCoverage(existingAntenna)) {
                hasOverlap = true;
                System.out.printf("Antenna %s overlaps with %s\n",
                                antenna.getAntennaId(), existingAntenna.getAntennaId());
                break;
            }
        }
        
        if (hasOverlap) {
            antennas.add(antenna);
            System.out.printf("Added antenna %s to network %s (total: %d)\n",
                            antenna.getAntennaId(), networkName, antennas.size());
            return true;
        } else {
            System.out.printf("REJECTED: Antenna %s has no overlapping coverage (isolated)\n",
                            antenna.getAntennaId());
            return false;
        }
    }
    
    public Antenna findNearestAntenna(double x, double y) {
        if (antennas.isEmpty()) {
            System.out.println("Network has no antennas");
            return null;
        }
        
        Antenna nearest = null;
        double minDistance = Double.MAX_VALUE;
        
        for (Antenna antenna : antennas) {
            double distance = antenna.getDistance(x, y);
            
            if (distance < minDistance && antenna.isInRange(x, y) && antenna.canAcceptNewCall()) {
                minDistance = distance;
                nearest = antenna;
            }
        }
        
        if (nearest != null) {
            System.out.printf("Found antenna %s at distance %.2f\n", nearest.getAntennaId(), minDistance);
        } else {
            System.out.printf("No available antenna found at position (%.2f, %.2f)\n", x, y);
        }
        
        return nearest;
    }
    
    public Antenna findNearestAntenna(Point2D position) {
        return findNearestAntenna(position.getX(), position.getY());
    }
    
    public boolean isInCoverage(double x, double y) {
        for (Antenna antenna : antennas) {
            if (antenna.isInRange(x, y)) {
                return true;
            }
        }
        return false;
    }
    
    public boolean isInCoverage(Point2D position) {
        return isInCoverage(position.getX(), position.getY());
    }
    
    public Antenna connectPhoneToAntenna(Phone phone) {
        Point2D phonePos = phone.getPosition();
        Antenna antenna = findNearestAntenna(phonePos);
        
        if (antenna != null && antenna.incrementActiveCalls()) {
            System.out.printf("Phone %s connected to antenna %s\n",
                            phone.getPhoneId(), antenna.getAntennaId());
            return antenna;
        }
        
        System.out.printf("Failed to connect phone %s to network\n", phone.getPhoneId());
        return null;
    }
    
    public void disconnectPhoneFromAntenna(Phone phone, Antenna antenna) {
        if (antenna != null) {
            antenna.decrementActiveCalls();
            System.out.printf("Phone %s disconnected from antenna %s\n",
                            phone.getPhoneId(), antenna.getAntennaId());
        }
    }
    
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Network[Name=%s, Antennas=%d]\n", networkName, antennas.size()));
        for (Antenna antenna : antennas) {
            sb.append("  - ").append(antenna).append("\n");
        }
        return sb.toString();
    }
}