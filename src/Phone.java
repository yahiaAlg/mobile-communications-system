// ============================================
// Phone.java
// ============================================

class Phone {
    private final String phoneId;
    private double batteryLevel;
    private Point2D position;
    private SimCard simCard;
    private boolean onCall;
    private Antenna connectedAntenna;
    
    private static final double MIN_BATTERY_FOR_CALL = 10.0;
    private static final double BATTERY_DRAIN_PER_SECOND = 0.1;
    
    public Phone(String phoneId, double batteryLevel, double x, double y) {
        if (phoneId == null || phoneId.trim().isEmpty()) {
            throw new IllegalArgumentException("Phone ID cannot be null or empty");
        }
        if (batteryLevel < 0 || batteryLevel > 100) {
            throw new IllegalArgumentException("Battery level must be between 0 and 100");
        }
        this.phoneId = phoneId;
        this.batteryLevel = batteryLevel;
        this.position = new Point2D(x, y);
        this.simCard = null;
        this.onCall = false;
        this.connectedAntenna = null;
    }
    
    // Getters
    public String getPhoneId() { return phoneId; }
    public double getBatteryLevel() { return batteryLevel; }
    public Point2D getPosition() { return position; }
    public SimCard getSimCard() { return simCard; }
    public boolean isOnCall() { return onCall; }
    public Antenna getConnectedAntenna() { return connectedAntenna; }
    
    public void setBatteryLevel(double batteryLevel) {
        if (batteryLevel < 0) batteryLevel = 0;
        if (batteryLevel > 100) batteryLevel = 100;
        this.batteryLevel = batteryLevel;
    }
    
    public void installSimCard(SimCard simCard) {
        this.simCard = simCard;
        System.out.printf("SIM %s installed in phone %s\n", simCard.getPhoneNumber(), phoneId);
    }
    
    public void removeSimCard() {
        if (simCard != null) {
            System.out.printf("SIM %s removed from phone %s\n", simCard.getPhoneNumber(), phoneId);
            this.simCard = null;
        }
    }
    
    public void moveTo(double x, double y) {
        this.position.setX(x);
        this.position.setY(y);
        System.out.printf("Phone %s moved to %s\n", phoneId, position);
    }
    
    public boolean isCharged() {
        return batteryLevel >= MIN_BATTERY_FOR_CALL;
    }
    
    private void drainBattery(double duration) {
        double drain = duration * BATTERY_DRAIN_PER_SECOND;
        batteryLevel = Math.max(0, batteryLevel - drain);
        System.out.printf("Phone %s battery drained by %.2f%% (now %.2f%%)\n",
                        phoneId, drain, batteryLevel);
    }
    
    public boolean canMakeCall(Network network, double duration) {
        if (!isCharged()) {
            System.out.printf("Phone %s: Low battery (%.2f%%)\n", phoneId, batteryLevel);
            return false;
        }
        
        if (simCard == null) {
            System.out.printf("Phone %s: No SIM card installed\n", phoneId);
            return false;
        }
        
        if (!simCard.isActive()) {
            System.out.printf("Phone %s: SIM %s is not active\n", phoneId, simCard.getPhoneNumber());
            return false;
        }
        
        if (!simCard.hasCredit(duration)) {
            System.out.printf("Phone %s: Insufficient credit (%.2f)\n", phoneId, simCard.getCreditBalance());
            return false;
        }
        
        if (onCall) {
            System.out.printf("Phone %s: Already on a call\n", phoneId);
            return false;
        }
        
        if (!network.isInCoverage(position)) {
            System.out.printf("Phone %s: Out of network coverage at %s\n", phoneId, position);
            return false;
        }
        
        return true;
    }
    
    public boolean canReceiveCall(Network network) {
        if (!isCharged()) {
            System.out.printf("Phone %s: Low battery, cannot receive\n", phoneId);
            return false;
        }
        
        if (onCall) {
            System.out.printf("Phone %s: Busy on another call\n", phoneId);
            return false;
        }
        
        if (!network.isInCoverage(position)) {
            System.out.printf("Phone %s: Out of coverage, cannot receive\n", phoneId);
            return false;
        }
        
        return true;
    }
    
    public boolean makeCall(Phone receiver, Network network, double duration) {
        System.out.printf("\n=== CALL INITIATED: %s → %s ===\n", this.phoneId, receiver.phoneId);
        
        if (!canMakeCall(network, duration)) {
            System.out.println("Call failed: Caller validation failed");
            return false;
        }
        
        if (!receiver.canReceiveCall(network)) {
            System.out.println("Call failed: Receiver cannot accept call");
            return false;
        }
        
        Antenna callerAntenna = network.connectPhoneToAntenna(this);
        if (callerAntenna == null) {
            System.out.println("Call failed: Caller cannot connect to antenna");
            return false;
        }
        this.connectedAntenna = callerAntenna;
        
        Antenna receiverAntenna = network.connectPhoneToAntenna(receiver);
        if (receiverAntenna == null) {
            System.out.println("Call failed: Receiver cannot connect to antenna");
            network.disconnectPhoneFromAntenna(this, callerAntenna);
            this.connectedAntenna = null;
            return false;
        }
        receiver.connectedAntenna = receiverAntenna;
        
        this.onCall = true;
        receiver.onCall = true;
        
        System.out.printf("CALL IN PROGRESS for %.2f seconds...\n", duration);
        
        this.drainBattery(duration);
        receiver.drainBattery(duration);
        this.simCard.deductCredit(duration);
        
        network.disconnectPhoneFromAntenna(this, callerAntenna);
        network.disconnectPhoneFromAntenna(receiver, receiverAntenna);
        
        this.onCall = false;
        receiver.onCall = false;
        this.connectedAntenna = null;
        receiver.connectedAntenna = null;
        
        System.out.println("=== CALL COMPLETED SUCCESSFULLY ===\n");
        return true;
    }
    
    public boolean makeMovingCall(Phone receiver, Network network, Point2D[] positions) {
        System.out.printf("\n=== MOVING CALL INITIATED: %s → %s ===\n", this.phoneId, receiver.phoneId);
        
        if (positions == null || positions.length == 0) {
            System.out.println("No positions provided for moving call");
            return false;
        }
        
        double estimatedDuration = positions.length;
        
        if (!canMakeCall(network, estimatedDuration)) {
            System.out.println("Call failed: Initial validation failed");
            return false;
        }
        
        if (!receiver.canReceiveCall(network)) {
            System.out.println("Call failed: Receiver cannot accept call");
            return false;
        }
        
        Antenna callerAntenna = network.connectPhoneToAntenna(this);
        if (callerAntenna == null) {
            return false;
        }
        this.connectedAntenna = callerAntenna;
        
        Antenna receiverAntenna = network.connectPhoneToAntenna(receiver);
        if (receiverAntenna == null) {
            network.disconnectPhoneFromAntenna(this, callerAntenna);
            this.connectedAntenna = null;
            return false;
        }
        receiver.connectedAntenna = receiverAntenna;
        
        this.onCall = true;
        receiver.onCall = true;
        
        int secondsCompleted = 0;
        for (int i = 0; i < positions.length; i++) {
            Point2D newPos = positions[i];
            
            System.out.printf("Second %d: Moving to %s\n", i + 1, newPos);
            this.moveTo(newPos.getX(), newPos.getY());
            
            if (!network.isInCoverage(this.position)) {
                System.out.println("\n*** CALL DROPPED: Moved out of coverage! ***\n");
                
                network.disconnectPhoneFromAntenna(this, callerAntenna);
                network.disconnectPhoneFromAntenna(receiver, receiverAntenna);
                
                this.simCard.deductCredit(secondsCompleted);
                this.drainBattery(secondsCompleted);
                receiver.drainBattery(secondsCompleted);
                
                this.onCall = false;
                receiver.onCall = false;
                this.connectedAntenna = null;
                receiver.connectedAntenna = null;
                
                return false;
            }
            
            secondsCompleted++;
        }
        
        this.drainBattery(secondsCompleted);
        receiver.drainBattery(secondsCompleted);
        this.simCard.deductCredit(secondsCompleted);
        
        network.disconnectPhoneFromAntenna(this, callerAntenna);
        network.disconnectPhoneFromAntenna(receiver, receiverAntenna);
        
        this.onCall = false;
        receiver.onCall = false;
        this.connectedAntenna = null;
        receiver.connectedAntenna = null;
        
        System.out.println("=== MOVING CALL COMPLETED SUCCESSFULLY ===\n");
        return true;
    }
    
    public boolean receiveCall(Phone caller, Network network) {
        System.out.printf("Phone %s receiving call from %s\n", this.phoneId, caller.phoneId);
        return canReceiveCall(network);
    }
    
    public void endCall() {
        if (onCall) {
            onCall = false;
            System.out.printf("Phone %s ended call\n", phoneId);
        }
    }
    
    @Override
    public String toString() {
        String simInfo = (simCard != null) ? simCard.getPhoneNumber() : "No SIM";
        return String.format("Phone[ID=%s, Battery=%.2f%%, Pos=%s, SIM=%s, OnCall=%s]",
                           phoneId, batteryLevel, position, simInfo, onCall);
    }
}
