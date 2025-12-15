# Mobile Communication System - Complete Design & Implementation Guide

## Table of Contents
1. [Design Philosophy & Intuition](#design-philosophy)
2. [Class Diagram with Relationships](#class-diagram)
3. [Detailed Class Design](#detailed-design)
4. [Complete Java Implementation](#java-implementation)
5. [Testing & Edge Cases](#testing)

---

## 1. Design Philosophy & Intuition {#design-philosophy}

### Core OOP Principles Applied

#### 1.1 Encapsulation
**Why?** Each component (Phone, SimCard, Antenna) should manage its own state and hide internal complexity.

**Example:** A Phone shouldn't directly manipulate an Antenna's active call count. Instead, it requests the Antenna to accept a call, and the Antenna decides based on its own rules.

#### 1.2 Single Responsibility Principle
**Philosophy:** Each class should have ONE reason to change.

- **Phone**: Manages device state (battery, position, calling)
- **SimCard**: Manages identity and billing (number, credit)
- **Antenna**: Manages local coverage and capacity
- **Network**: Manages infrastructure and routing

#### 1.3 Composition vs Aggregation
**Understanding the difference:**

**Composition (Strong ownership):**
- SimCard → Phone: A SIM card's lifecycle is tied to being "in a phone" for this system
- When we model it, the Phone creates/manages the SimCard relationship

**Aggregation (Weak ownership):**
- Antenna → Network: Antennas can exist independently; the Network just groups them
- Network doesn't control Antenna lifecycle

---

## 2. Class Diagram with Relationships {#class-diagram}

```mermaid
classDiagram
    class Phone {
        -String phoneId
        -double batteryLevel
        -double posX
        -double posY
        -SimCard simCard
        -boolean onCall
        -Antenna connectedAntenna
        +Phone(phoneId, batteryLevel, posX, posY)
        +installSimCard(SimCard)
        +makeCall(Phone, Network, duration)
        +makeMovingCall(Phone, Network, positions)
        +receiveCall(Phone, Network)
        +endCall()
        +moveTo(x, y)
        +isCharged()
        +canMakeCall(Network)
        +canReceiveCall(Network)
    }
    
    class SimCard {
        -String phoneNumber
        -boolean isActive
        -double creditBalance
        +SimCard(phoneNumber, initialCredit)
        +activate()
        +deactivate()
        +deductCredit(amount)
        +hasCredit(amount)
        +addCredit(amount)
    }
    
    class Antenna {
        -String antennaId
        -double posX
        -double posY
        -double coverageRadius
        -int maxCapacity
        -int activeCallsCount
        +Antenna(id, x, y, radius, capacity)
        +isInRange(x, y)
        +canAcceptNewCall()
        +incrementActiveCalls()
        +decrementActiveCalls()
        +getDistance(x, y)
    }
    
    class Network {
        -String networkName
        -List~Antenna~ antennas
        +Network(name)
        +addAntenna(Antenna)
        +findNearestAntenna(x, y)
        +isInCoverage(x, y)
        +connectPhoneToAntenna(Phone)
        +disconnectPhoneFromAntenna(Phone)
    }
    
    Phone "1" --o "0..1" SimCard : has
    Phone "0..*" --> "0..1" Antenna : connects to
    Network "1" o-- "0..*" Antenna : manages
    Antenna "1" -- "0..*" Phone : serves
```

### Relationship Explanation

| Relationship | Type | Multiplicity | Meaning |
|--------------|------|--------------|---------|
| Phone → SimCard | **Composition** | 1 to 0..1 | A phone can have zero or one SIM card. The SIM card exists for the phone's use. |
| Phone → Antenna | **Association** | * to 0..1 | Many phones can connect to zero or one antenna at a time (when in coverage). |
| Network → Antenna | **Aggregation** | 1 to * | A network aggregates multiple antennas. Antennas can exist without the network. |
| Antenna → Phone | **Association** | 1 to * | An antenna serves multiple phones simultaneously (up to capacity). |

---

## 3. Detailed Class Design {#detailed-design}

### 3.1 Phone Class Design

**Design Intuition:**
Think of a Phone as having three states to validate:
1. **Physical State**: Battery level, position
2. **Logical State**: Has SIM? On call?
3. **Network State**: Connected to antenna?

**Key Design Decisions:**

```
Battery Management:
- Store as percentage (0-100)
- Calls consume battery over time
- Below threshold (e.g., 10%) → can't make calls

Position Management:
- Use Cartesian coordinates (x, y)
- Simple for distance calculations
- Allows easy "movement" during calls

Call State:
- Boolean flag: onCall
- Prevents call collision (can't receive when calling)
- Must be reset when call ends
```

**Method Logic Flow:**

```
makeCall(receiver, network, duration):
├─ Pre-checks:
│  ├─ Am I charged? (battery > threshold)
│  ├─ Do I have a SIM?
│  ├─ Is SIM active?
│  ├─ Do I have credit?
│  ├─ Am I already on a call?
│  └─ Can receiver receive?
├─ Network Connection:
│  ├─ Find nearest antenna
│  ├─ Check if in range
│  └─ Check antenna capacity
├─ Execute Call:
│  ├─ Deduct credit
│  ├─ Increment antenna calls
│  ├─ Set both phones to "onCall"
│  ├─ Consume battery
│  └─ Decrement antenna calls
└─ Cleanup:
   └─ Reset call states
```

### 3.2 SimCard Class Design

**Design Intuition:**
The SimCard is the "identity" and "payment method" for telecommunications.

**Key Design Decisions:**

```
Phone Number:
- Immutable (final) - never changes
- String format for flexibility (can include country codes)

Activation State:
- A SIM can be inserted but inactive (e.g., not registered)
- Only active SIMs can make/receive calls

Credit System:
- Per-second billing model (simple)
- Credit check BEFORE call (fail fast)
- Deduction AFTER successful call
```

**Why separate activation from credit?**
- Real-world analogy: You can have an inactive SIM with credit
- Allows for "suspension" without losing money

### 3.3 Antenna Class Design

**Design Intuition:**
An Antenna is like a "gatekeeper" - it has coverage and capacity limits.

**Key Design Decisions:**

```
Coverage Model:
- Circular coverage (radius-based)
- Easy to calculate: distance = sqrt((x2-x1)² + (y2-y1)²)
- If distance <= radius → in range

Capacity Management:
- Track current active calls
- Max capacity prevents overload
- Atomic operations (increment/decrement)

Why separate canAcceptNewCall() from incrementActiveCalls()?
- Separation of concerns: checking vs. modifying
- Allows for pre-validation without side effects
```

**Edge Case Handling:**

```
What if phone moves during call?
├─ Option 1: Hard disconnect (project requirement)
│  └─ Check position every time unit
│     └─ If out of range → end call immediately
│
└─ Option 2: Handoff (real-world, not in requirements)
   └─ Transfer to another antenna
```

### 3.4 Network Class Design

**Design Intuition:**
The Network is the "coordinator" - it knows all antennas and routes connections.

**Key Design Decisions:**

```
Antenna Management:
- Store in ArrayList for flexibility
- Validate connectivity when adding (overlapping coverage)

Why enforce overlapping coverage?
- Prevents "island" antennas
- Ensures network continuity
- Models real-world network planning

Finding Nearest Antenna:
- Iterate all antennas
- Calculate distance to each
- Return closest one that:
  1. Is in range of the phone
  2. Has available capacity
```

**Algorithm: Adding Antenna with Connectivity Check**

```
addAntenna(newAntenna):
├─ If network is empty:
│  └─ Add directly (first antenna, no check needed)
└─ Else:
   ├─ For each existing antenna:
   │  └─ Calculate distance between antennas
   │     └─ If distance <= (radius1 + radius2):
   │        └─ Coverages overlap! ✓
   └─ If no overlap found:
      └─ Reject antenna (isolated)
```

---

## 4. Complete Java Implementation {#java-implementation}

### 4.1 Point2D Helper Class

```java
/**
 * Helper class to represent 2D coordinates
 * Simplifies position management across classes
 */
public class Point2D {
    private double x;
    private double y;
    
    public Point2D(double x, double y) {
        this.x = x;
        this.y = y;
    }
    
    public double getX() { return x; }
    public double getY() { return y; }
    
    public void setX(double x) { this.x = x; }
    public void setY(double y) { this.y = y; }
    
    /**
     * Calculate Euclidean distance to another point
     * Formula: sqrt((x2-x1)² + (y2-y1)²)
     */
    public double distanceTo(Point2D other) {
        double dx = this.x - other.x;
        double dy = this.y - other.y;
        return Math.sqrt(dx * dx + dy * dy);
    }
    
    public double distanceTo(double x, double y) {
        double dx = this.x - x;
        double dy = this.y - y;
        return Math.sqrt(dx * dx + dy * dy);
    }
    
    @Override
    public String toString() {
        return String.format("(%.2f, %.2f)", x, y);
    }
}
```

### 4.2 SimCard Class

```java
/**
 * Represents a SIM card with phone number, activation state, and credit
 * 
 * Design Philosophy:
 * - Immutable phone number (identity)
 * - Manages its own credit (encapsulation)
 * - Activation state separate from credit state
 */
public class SimCard {
    // Attributes
    private final String phoneNumber;  // Immutable - never changes
    private boolean isActive;           // Can this SIM communicate?
    private double creditBalance;       // In currency units
    
    // Constants
    private static final double COST_PER_SECOND = 0.1;  // Cost rate
    
    /**
     * Constructor - Creates a new SIM card
     * @param phoneNumber Unique phone number (immutable)
     * @param initialCredit Starting credit amount
     */
    public SimCard(String phoneNumber, double initialCredit) {
        if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("Phone number cannot be null or empty");
        }
        if (initialCredit < 0) {
            throw new IllegalArgumentException("Initial credit cannot be negative");
        }
        
        this.phoneNumber = phoneNumber;
        this.creditBalance = initialCredit;
        this.isActive = false;  // Start inactive (must be activated)
    }
    
    // Getters
    public String getPhoneNumber() { 
        return phoneNumber; 
    }
    
    public boolean isActive() { 
        return isActive; 
    }
    
    public double getCreditBalance() { 
        return creditBalance; 
    }
    
    /**
     * Activates the SIM card
     * Once active, it can be used for communication
     */
    public void activate() {
        this.isActive = true;
        System.out.println("SIM " + phoneNumber + " activated.");
    }
    
    /**
     * Deactivates the SIM card
     * Prevents communication but preserves credit
     */
    public void deactivate() {
        this.isActive = false;
        System.out.println("SIM " + phoneNumber + " deactivated.");
    }
    
    /**
     * Checks if SIM has sufficient credit for a call
     * @param duration Call duration in seconds
     * @return true if credit is sufficient
     */
    public boolean hasCredit(double duration) {
        double requiredCredit = duration * COST_PER_SECOND;
        return creditBalance >= requiredCredit;
    }
    
    /**
     * Deducts credit for a completed call
     * @param duration Call duration in seconds
     * @return true if deduction successful
     * 
     * Design Note: Only deduct AFTER call completes successfully
     */
    public boolean deductCredit(double duration) {
        double cost = duration * COST_PER_SECOND;
        
        if (creditBalance >= cost) {
            creditBalance -= cost;
            System.out.printf("Deducted %.2f credits. Remaining: %.2f\n", 
                            cost, creditBalance);
            return true;
        }
        return false;
    }
    
    /**
     * Adds credit to the SIM card (top-up)
     * @param amount Amount to add
     */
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
```

### 4.3 Antenna Class

```java
/**
 * Represents a cellular antenna with coverage area and capacity
 * 
 * Design Philosophy:
 * - Manages its own capacity (doesn't let others directly manipulate count)
 * - Provides query methods (isInRange, canAcceptNewCall)
 * - Provides state-change methods (increment/decrement calls)
 * - Atomic operations for thread-safety consideration
 */
public class Antenna {
    // Attributes
    private final String antennaId;      // Unique identifier
    private Point2D position;             // Antenna location
    private double coverageRadius;        // Coverage area radius
    private final int maxCapacity;       // Max simultaneous calls
    private int activeCallsCount;         // Current active calls
    
    /**
     * Constructor - Creates a new antenna
     * @param antennaId Unique identifier
     * @param x X coordinate
     * @param y Y coordinate
     * @param coverageRadius Coverage radius in units
     * @param maxCapacity Maximum simultaneous calls
     */
    public Antenna(String antennaId, double x, double y, 
                   double coverageRadius, int maxCapacity) {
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
    public String getAntennaId() { 
        return antennaId; 
    }
    
    public Point2D getPosition() { 
        return position; 
    }
    
    public double getCoverageRadius() { 
        return coverageRadius; 
    }
    
    public int getMaxCapacity() { 
        return maxCapacity; 
    }
    
    public int getActiveCallsCount() { 
        return activeCallsCount; 
    }
    
    // Setters
    public void setCoverageRadius(double coverageRadius) {
        if (coverageRadius <= 0) {
            throw new IllegalArgumentException("Coverage radius must be positive");
        }
        this.coverageRadius = coverageRadius;
    }
    
    /**
     * Checks if a given position is within coverage
     * @param x X coordinate
     * @param y Y coordinate
     * @return true if position is within coverage radius
     * 
     * Logic: Distance from antenna to point <= coverage radius
     */
    public boolean isInRange(double x, double y) {
        double distance = getDistance(x, y);
        return distance <= coverageRadius;
    }
    
    public boolean isInRange(Point2D point) {
        return isInRange(point.getX(), point.getY());
    }
    
    /**
     * Calculates distance from antenna to a point
     * @param x X coordinate
     * @param y Y coordinate
     * @return Euclidean distance
     */
    public double getDistance(double x, double y) {
        return position.distanceTo(x, y);
    }
    
    public double getDistance(Point2D point) {
        return position.distanceTo(point);
    }
    
    /**
     * Checks if antenna can accept a new call
     * @return true if current calls < max capacity
     * 
     * Design Note: This is a READ operation (doesn't modify state)
     * Use before attempting to increment
     */
    public boolean canAcceptNewCall() {
        return activeCallsCount < maxCapacity;
    }
    
    /**
     * Increments active call count
     * @return true if increment successful (capacity available)
     * 
     * Design Note: This is a WRITE operation
     * Fails if at capacity (defensive programming)
     */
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
    
    /**
     * Decrements active call count
     * @return true if decrement successful
     * 
     * Design Note: Synchronized for thread-safety
     * Defensive check prevents negative counts
     */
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
    
    /**
     * Checks if two antennas have overlapping coverage
     * Used by Network to validate connectivity
     * @param other Another antenna
     * @return true if coverage areas overlap
     * 
     * Logic: Distance between centers <= sum of radii
     */
    public boolean hasOverlappingCoverage(Antenna other) {
        double distanceBetween = this.position.distanceTo(other.position);
        double combinedRadius = this.coverageRadius + other.coverageRadius;
        return distanceBetween <= combinedRadius;
    }
    
    @Override
    public String toString() {
        return String.format("Antenna[ID=%s, Pos=%s, Radius=%.2f, Calls=%d/%d]",
                           antennaId, position, coverageRadius, 
                           activeCallsCount, maxCapacity);
    }
}
```

### 4.4 Network Class

```java
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a mobile network comprising multiple antennas
 * 
 * Design Philosophy:
 * - Aggregates antennas (weak ownership)
 * - Enforces connectivity constraint (no isolated antennas)
 * - Provides routing services (find nearest antenna)
 * - Manages phone-antenna connections
 */
public class Network {
    // Attributes
    private final String networkName;
    private List<Antenna> antennas;
    
    /**
     * Constructor - Creates a new network
     * @param networkName Network identifier
     */
    public Network(String networkName) {
        if (networkName == null || networkName.trim().isEmpty()) {
            throw new IllegalArgumentException("Network name cannot be null or empty");
        }
        this.networkName = networkName;
        this.antennas = new ArrayList<>();
    }
    
    // Getters
    public String getNetworkName() {
        return networkName;
    }
    
    public List<Antenna> getAntennas() {
        return new ArrayList<>(antennas);  // Return copy for encapsulation
    }
    
    public int getAntennaCount() {
        return antennas.size();
    }
    
    /**
     * Adds an antenna to the network
     * 
     * CRITICAL CONSTRAINT: New antenna must have overlapping coverage
     * with at least one existing antenna (prevents isolated antennas)
     * 
     * @param antenna Antenna to add
     * @return true if added successfully
     * 
     * Algorithm:
     * 1. If network empty → add directly (first antenna)
     * 2. Else → check overlap with existing antennas
     * 3. If overlap found → add
     * 4. If no overlap → reject
     */
    public boolean addAntenna(Antenna antenna) {
        if (antenna == null) {
            throw new IllegalArgumentException("Antenna cannot be null");
        }
        
        // First antenna - no connectivity check needed
        if (antennas.isEmpty()) {
            antennas.add(antenna);
            System.out.printf("Added first antenna %s to network %s\n",
                            antenna.getAntennaId(), networkName);
            return true;
        }
        
        // Check connectivity with existing antennas
        boolean hasOverlap = false;
        for (Antenna existingAntenna : antennas) {
            if (antenna.hasOverlappingCoverage(existingAntenna)) {
                hasOverlap = true;
                System.out.printf("Antenna %s overlaps with %s\n",
                                antenna.getAntennaId(), 
                                existingAntenna.getAntennaId());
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
    
    /**
     * Finds the nearest antenna to a given position
     * 
     * @param x X coordinate
     * @param y Y coordinate
     * @return Nearest antenna within range, or null if none found
     * 
     * Algorithm:
     * 1. Iterate through all antennas
     * 2. Find the closest one
     * 3. Verify it's within range
     * 4. Verify it has capacity
     * 5. Return antenna or null
     */
    public Antenna findNearestAntenna(double x, double y) {
        if (antennas.isEmpty()) {
            System.out.println("Network has no antennas");
            return null;
        }
        
        Antenna nearest = null;
        double minDistance = Double.MAX_VALUE;
        
        // Find closest antenna
        for (Antenna antenna : antennas) {
            double distance = antenna.getDistance(x, y);
            
            // Must be: 1) Closer than current nearest
            //          2) Within range
            //          3) Has capacity
            if (distance < minDistance && 
                antenna.isInRange(x, y) && 
                antenna.canAcceptNewCall()) {
                
                minDistance = distance;
                nearest = antenna;
            }
        }
        
        if (nearest != null) {
            System.out.printf("Found antenna %s at distance %.2f\n",
                            nearest.getAntennaId(), minDistance);
        } else {
            System.out.println("No available antenna found at position " + 
                             String.format("(%.2f, %.2f)", x, y));
        }
        
        return nearest;
    }
    
    public Antenna findNearestAntenna(Point2D position) {
        return findNearestAntenna(position.getX(), position.getY());
    }
    
    /**
     * Checks if a position is within network coverage
     * (within range of ANY antenna)
     * 
     * @param x X coordinate
     * @param y Y coordinate
     * @return true if position is covered by at least one antenna
     */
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
    
    /**
     * Connects a phone to the best available antenna
     * 
     * @param phone Phone to connect
     * @return Connected antenna or null if connection failed
     * 
     * This is a convenience method that:
     * 1. Finds nearest antenna
     * 2. Increments its call count
     * 3. Returns the antenna
     */
    public Antenna connectPhoneToAntenna(Phone phone) {
        Point2D phonePos = phone.getPosition();
        Antenna antenna = findNearestAntenna(phonePos);
        
        if (antenna != null && antenna.incrementActiveCalls()) {
            System.out.printf("Phone %s connected to antenna %s\n",
                            phone.getPhoneId(), antenna.getAntennaId());
            return antenna;
        }
        
        System.out.printf("Failed to connect phone %s to network\n",
                        phone.getPhoneId());
        return null;
    }
    
    /**
     * Disconnects a phone from an antenna
     * 
     * @param phone Phone to disconnect
     * @param antenna Antenna to disconnect from
     */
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
        sb.append(String.format("Network[Name=%s, Antennas=%d]\n", 
                               networkName, antennas.size()));
        for (Antenna antenna : antennas) {
            sb.append("  - ").append(antenna).append("\n");
        }
        return sb.toString();
    }
}
```

### 4.5 Phone Class

```java
/**
 * Represents a mobile phone device
 * 
 * Design Philosophy:
 * - Manages device state (battery, position, call status)
 * - Owns a SimCard (composition)
 * - Interacts with Network for connectivity
 * - Enforces all call preconditions
 */
public class Phone {
    // Attributes
    private final String phoneId;         // Unique identifier
    private double batteryLevel;          // 0-100 percentage
    private Point2D position;             // Current location
    private SimCard simCard;              // Installed SIM (can be null)
    private boolean onCall;               // Currently on a call?
    private Antenna connectedAntenna;     // Current antenna connection
    
    // Constants
    private static final double MIN_BATTERY_FOR_CALL = 10.0;  // Minimum 10%
    private static final double BATTERY_DRAIN_PER_SECOND = 0.1; // 0.1% per second
    
    /**
     * Constructor - Creates a new phone
     * @param phoneId Unique identifier
     * @param batteryLevel Initial battery level (0-100)
     * @param x Initial X coordinate
     * @param y Initial Y coordinate
     */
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
        this.simCard = null;              // No SIM initially
        this.onCall = false;
        this.connectedAntenna = null;
    }
    
    // Getters
    public String getPhoneId() { 
        return phoneId; 
    }
    
    public double getBatteryLevel() { 
        return batteryLevel; 
    }
    
    public Point2D getPosition() { 
        return position; 
    }
    
    public SimCard getSimCard() { 
        return simCard; 
    }
    
    public boolean isOnCall() { 
        return onCall; 
    }
    
    public Antenna getConnectedAntenna() { 
        return connectedAntenna; 
    }
    
    // Setters
    public void setBatteryLevel(double batteryLevel) {
        if (batteryLevel < 0) batteryLevel = 0;
        if (batteryLevel > 100) batteryLevel = 100;
        this.batteryLevel = batteryLevel;
    }
    
    /**
     * Installs a SIM card in the phone
     * @param simCard SIM card to install
     */
    public void installSimCard(SimCard simCard) {
        this.simCard = simCard;
        System.out.printf("SIM %s installed in phone %s\n",
                        simCard.getPhoneNumber(), phoneId);
    }
    
    /**
     * Removes the SIM card from the phone
     */
    public void removeSimCard() {
        if (simCard != null) {
            System.out.printf("SIM %s removed from phone %s\n",
                            simCard.getPhoneNumber(), phoneId);
            this.simCard = null;
        }
    }
    
    /**
     * Moves the phone to a new position
     * @param x New X coordinate
     * @param y New Y coordinate
     */
    public void moveTo(double x, double y) {
        this.position.setX(x);
        this.position.setY(y);
        System.out.printf("Phone %s moved to %s\n", phoneId, position);
    }
    
    /**
     * Checks if phone is sufficiently charged
     * @return true if battery > minimum threshold
     */
    public boolean isCharged() {
        return batteryLevel >= MIN_BATTERY_FOR_CALL;
    }
    
    /**
     * Drains battery based on call duration
     * @param duration Duration in seconds
     */
    private void drainBattery(double duration) {
        double drain = duration * BATTERY_DRAIN_PER_SECOND;
        batteryLevel = Math.max(0, batteryLevel - drain);
        System.out.printf("Phone %s battery drained by %.2f%% (now %.2f%%)\n",
                        phoneId, drain, batteryLevel);
    }
    
    /**
     * Comprehensive check if phone can make a call
     * 
     * Preconditions:
     * 1. Battery sufficient
     * 2. Has SIM card
     * 3. SIM is active
     * 4. Has credit for duration
     * 5. Not already on call
     * 6. In network coverage
     * 
     * @param network Network to check coverage
     * @param duration Intended call duration
     * @return true if all conditions met
     */
    public boolean canMakeCall(Network network, double duration) {
        // Check 1: Battery
        if (!isCharged()) {
            System.out.printf("Phone %s: Low battery (%.2f%%)\n", phoneId, batteryLevel);
            return false;
        }
        
        // Check 2: Has SIM
        if (simCard == null) {
            System.out.printf("Phone %s: No SIM card installed\n", phoneId);
            return false;
        }
        
        // Check 3: SIM active
        if (!simCard.isActive()) {
            System.out.printf("Phone %s: SIM %s is not active\n", 
                            phoneId, simCard.getPhoneNumber());
            return false;
        }
        
        // Check 4: Has credit
        if (!simCard.hasCredit(duration)) {
            System.out.printf("Phone %s: Insufficient credit (%.2f)\n",
                            phoneId, simCard.getCreditBalance());
            return false;
        }
        
        // Check 5: Not on call
        if (onCall) {
            System.out.printf("Phone %s: Already on a call\n", phoneId);
            return false;
        }
        
        // Check 6: In coverage
        if (!network.isInCoverage(position)) {
            System.out.printf("Phone %s: Out of network coverage at %s\n",
                            phoneId, position);
            return false;
        }
        
        return true;
    }
    
    /**
     * Check if phone can receive a call
     * 
     * Preconditions:
     * 1. Battery sufficient
     * 2. Not on call
     * 3. In network coverage
     * 
     * @param network Network to check coverage
     * @return true if can receive
     */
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
    
    /**
     * Makes a call to another phone (stationary)
     * 
     * @param receiver Phone receiving the call
     * @param network Network infrastructure
     * @param duration Call duration in seconds
     * @return true if call completed successfully
     */
    public boolean makeCall(Phone receiver, Network network, double duration) {
        System.out.printf("\n=== CALL INITIATED: %s → %s ===\n",
                        this.phoneId, receiver.phoneId);
        
        // Validate caller can make call
        if (!canMakeCall(network, duration)) {
            System.out.println("Call failed: Caller validation failed");
            return false;
        }
        
        // Validate receiver can receive call
        if (!receiver.canReceiveCall(network)) {
            System.out.println("Call failed: Receiver cannot accept call");
            return false;
        }
        
        // Connect caller to antenna
        Antenna callerAntenna = network.connectPhoneToAntenna(this);
        if (callerAntenna == null) {
            System.out.println("Call failed: Caller cannot connect to antenna");
            return false;
        }
        this.connectedAntenna = callerAntenna;
        
        // Connect receiver to antenna (can be different)
        Antenna receiverAntenna = network.connectPhoneToAntenna(receiver);
        if (receiverAntenna == null) {
            System.out.println("Call failed: Receiver cannot connect to antenna");
            // Disconnect caller
            network.disconnectPhoneFromAntenna(this, callerAntenna);
            this.connectedAntenna = null;
            return false;
        }
        receiver.connectedAntenna = receiverAntenna;
        
        // Set both phones on call
        this.onCall = true;
        receiver.onCall = true;
        
        // Simulate call
        System.out.printf("CALL IN PROGRESS for %.2f seconds...\n", duration);
        
        // Drain battery for both phones
        this.drainBattery(duration);
        receiver.drainBattery(duration);
        
        // Deduct credit
        this.simCard.deductCredit(duration);
        
        // End call - disconnect from antennas
        network.disconnectPhoneFromAntenna(this, callerAntenna);
        network.disconnectPhoneFromAntenna(receiver, receiverAntenna);
        
        // Reset call states
        this.onCall = false;
        receiver.onCall = false;
        this.connectedAntenna = null;
        receiver.connectedAntenna = null;
        
        System.out.println("=== CALL COMPLETED SUCCESSFULLY ===\n");
        return true;
    }
    
    /**
     * Makes a call while moving (position changes during call)
     * 
     * CRITICAL: If caller moves out of coverage, call drops immediately
     * 
     * @param receiver Phone receiving the call
     * @param network Network infrastructure
     * @param positions Array of positions caller moves through during call
     * @return true if call completed without dropping
     */
    public boolean makeMovingCall(Phone receiver, Network network, Point2D[] positions) {
        System.out.printf("\n=== MOVING CALL INITIATED: %s → %s ===\n",
                        this.phoneId, receiver.phoneId);
        
        if (positions == null || positions.length == 0) {
            System.out.println("No positions provided for moving call");
            return false;
        }
        
        // Initial validation (same as stationary call)
        double estimatedDuration = positions.length;  // 1 second per position
        
        if (!canMakeCall(network, estimatedDuration)) {
            System.out.println("Call failed: Initial validation failed");
            return false;
        }
        
        if (!receiver.canReceiveCall(network)) {
            System.out.println("Call failed: Receiver cannot accept call");
            return false;
        }
        
        // Connect both phones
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
        
        // Set on call
        this.onCall = true;
        receiver.onCall = true;
        
        // Simulate moving call
        int secondsCompleted = 0;
        for (int i = 0; i < positions.length; i++) {
            Point2D newPos = positions[i];
            
            System.out.printf("Second %d: Moving to %s\n", i + 1, newPos);
            this.moveTo(newPos.getX(), newPos.getY());
            
            // CRITICAL CHECK: Am I still in coverage?
            if (!network.isInCoverage(this.position)) {
                System.out.println("\n*** CALL DROPPED: Moved out of coverage! ***\n");
                
                // Immediate disconnect
                network.disconnectPhoneFromAntenna(this, callerAntenna);
                network.disconnectPhoneFromAntenna(receiver, receiverAntenna);
                
                // Deduct credit for time used
                this.simCard.deductCredit(secondsCompleted);
                
                // Drain battery for time used
                this.drainBattery(secondsCompleted);
                receiver.drainBattery(secondsCompleted);
                
                // Reset states
                this.onCall = false;
                receiver.onCall = false;
                this.connectedAntenna = null;
                receiver.connectedAntenna = null;
                
                return false;  // Call dropped
            }
            
            secondsCompleted++;
            
            // Simulate time passing
            try {
                Thread.sleep(100);  // Small delay for demonstration
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        
        // Call completed successfully
        this.drainBattery(secondsCompleted);
        receiver.drainBattery(secondsCompleted);
        this.simCard.deductCredit(secondsCompleted);
        
        // Disconnect
        network.disconnectPhoneFromAntenna(this, callerAntenna);
        network.disconnectPhoneFromAntenna(receiver, receiverAntenna);
        
        this.onCall = false;
        receiver.onCall = false;
        this.connectedAntenna = null;
        receiver.connectedAntenna = null;
        
        System.out.println("=== MOVING CALL COMPLETED SUCCESSFULLY ===\n");
        return true;
    }
    
    /**
     * Receive a call (called by Network/another Phone)
     * This method is called by the caller's makeCall method
     * 
     * @param caller Phone making the call
     * @param network Network infrastructure
     * @return true if call can be received
     */
    public boolean receiveCall(Phone caller, Network network) {
        System.out.printf("Phone %s receiving call from %s\n",
                        this.phoneId, caller.phoneId);
        return canReceiveCall(network);
    }
    
    /**
     * Ends an active call (manual termination)
     */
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
```

---

## 5. Testing & Edge Cases {#testing}

### 5.1 Main Test Program

```java
public class MobileCommunicationTest {
    public static void main(String[] args) {
        System.out.println("=================================");
        System.out.println("MOBILE COMMUNICATION SYSTEM TEST");
        System.out.println("=================================\n");
        
        // Setup Network
        Network network = setupNetwork();
        
        // Setup Phones
        Phone phone1 = setupPhone1();
        Phone phone2 = setupPhone2();
        
        // Test Scenarios
        testScenario1_SuccessfulCall(phone1, phone2, network);
        testScenario2_LowBattery(phone1, phone2, network);
        testScenario3_InsufficientCredit(phone1, phone2, network);
        testScenario4_OutOfCoverage(phone1, phone2, network);
        testScenario5_AntennaCapacity(phone1, phone2, network);
        testScenario6_MovingCall(phone1, phone2, network);
        testScenario7_IsolatedAntenna(network);
    }
    
    private static Network setupNetwork() {
        System.out.println("--- Setting Up Network ---");
        Network network = new Network("MobileNet");
        
        // Create antennas with overlapping coverage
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
        System.out.println("Result: " + (success ? "SUCCESS" : "FAILED"));
    }
    
    private static void testScenario2_LowBattery(Phone p1, Phone p2, Network net) {
        System.out.println("\n========================================");
        System.out.println("TEST 2: Low Battery");
        System.out.println("========================================");
        double originalBattery = p1.getBatteryLevel();
        p1.setBatteryLevel(5);  // Below threshold
        boolean success = p1.makeCall(p2, net, 10);
        System.out.println("Result: " + (success ? "UNEXPECTED SUCCESS" : "CORRECTLY FAILED"));
        p1.setBatteryLevel(originalBattery);  // Restore
    }
    
    private static void testScenario3_InsufficientCredit(Phone p1, Phone p2, Network net) {
        System.out.println("\n========================================");
        System.out.println("TEST 3: Insufficient Credit");
        System.out.println("========================================");
        // Drain credit
        p1.getSimCard().deductCredit(p1.getSimCard().getCreditBalance() - 0.5);
        boolean success = p1.makeCall(p2, net, 10);
        System.out.println("Result: " + (success ? "UNEXPECTED SUCCESS" : "CORRECTLY FAILED"));
        p1.getSimCard().addCredit(50);  // Restore
    }
    
    private static void testScenario4_OutOfCoverage(Phone p1, Phone p2, Network net) {
        System.out.println("\n========================================");
        System.out.println("TEST 4: Out of Coverage");
        System.out.println("========================================");
        Point2D originalPos = p1.getPosition();
        p1.moveTo(500, 500);  // Far from any antenna
        boolean success = p1.makeCall(p2, net, 10);
        System.out.println("Result: " + (success ? "UNEXPECTED SUCCESS" : "CORRECTLY FAILED"));
        p1.moveTo(originalPos.getX(), originalPos.getY());  // Restore
    }
    
    private static void testScenario5_AntennaCapacity(Phone p1, Phone p2, Network net) {
        System.out.println("\n========================================");
        System.out.println("TEST 5: Antenna At Capacity");
        System.out.println("========================================");
        // This would require creating multiple phones and saturating an antenna
        System.out.println("(Detailed implementation left as exercise)");
    }
    
    private static void testScenario6_MovingCall(Phone p1, Phone p2, Network net) {
        System.out.println("\n========================================");
        System.out.println("TEST 6: Moving Call");
        System.out.println("========================================");
        
        // Path that stays in coverage
        Point2D[] pathInCoverage = {
            new Point2D(15, 10),
            new Point2D(20, 10),
            new Point2D(25, 10),
            new Point2D(30, 10)
        };
        
        System.out.println("6A: Moving within coverage");
        boolean success1 = p1.makeMovingCall(p2, net, pathInCoverage);
        System.out.println("Result: " + (success1 ? "SUCCESS" : "FAILED"));
        
        // Reset position
        p1.moveTo(10, 10);
        
        // Path that goes out of coverage
        Point2D[] pathOutOfCoverage = {
            new Point2D(15, 10),
            new Point2D(20, 10),
            new Point2D(100, 100),  // Out of range!
            new Point2D(105, 105)
        };
        
        System.out.println("\n6B: Moving out of coverage");
        boolean success2 = p1.makeMovingCall(p2, net, pathOutOfCoverage);
        System.out.println("Result: " + (success2 ? "UNEXPECTED SUCCESS" : "CORRECTLY DROPPED"));
        
        // Reset
        p1.moveTo(10, 10);
    }
    
    private static void testScenario7_IsolatedAntenna(Network net) {
        System.out.println("\n========================================");
        System.out.println("TEST 7: Isolated Antenna Rejection");
        System.out.println("========================================");
        
        // Try to add antenna far from all others
        Antenna isolated = new Antenna("A-ISOLATED", 500, 500, 30, 5);
        boolean added = net.addAntenna(isolated);
        System.out.println("Result: " + (added ? "UNEXPECTED SUCCESS" : "CORRECTLY REJECTED"));
    }
}
```

### 5.2 Edge Cases & Solutions

#### Edge Case 1: Concurrent Calls on Same Antenna
**Problem:** Multiple phones trying to connect simultaneously
**Solution:** 
- Use `synchronized` keyword on increment/decrement methods
- Atomic capacity checks

#### Edge Case 2: Phone Moving During Call
**Problem:** Position changes mid-call
**Solution:**
- Check coverage at each time step
- Immediate disconnect if out of range
- Partial credit deduction for time used

#### Edge Case 3: Zero Battery Mid-Call
**Problem:** Battery drains to zero during call
**Solution:**
- Pre-check battery can last full duration
- Or: Monitor battery during call and drop if critical

#### Edge Case 4: Network with Single Antenna
**Problem:** First antenna has no overlap to check
**Solution:**
- Special case: If network empty, add without check
- Subsequent antennas must overlap with existing

#### Edge Case 5: Receiver Out of Coverage
**Problem:** Caller in coverage, receiver not
**Solution:**
- Check BOTH phones' coverage before connecting
- Fail fast if receiver can't connect

### 5.3 Design Pattern Summary

| Pattern | Where Used | Why |
|---------|------------|-----|
| **Encapsulation** | All classes | Hide internal state, expose through methods |
| **Composition** | Phone → SimCard | Strong lifecycle dependency |
| **Aggregation** | Network → Antenna | Weak association, independent lifecycles |
| **Fail-Fast** | All validations | Check all preconditions before executing |
| **Guard Clauses** | Public methods | Validate inputs at method entry |
| **Single Responsibility** | All classes | Each class has one clear purpose |

### 5.4 UML Sequence Diagram: Making a Call

```mermaid
sequenceDiagram
    participant C as Caller Phone
    participant N as Network
    participant A1 as Antenna 1
    participant A2 as Antenna 2
    participant R as Receiver Phone
    
    C->>C: canMakeCall(network, duration)?
    Note over C: Check: battery, SIM, credit, coverage
    
    C->>R: canReceiveCall(network)?
    Note over R: Check: battery, not busy, in coverage
    
    C->>N: connectPhoneToAntenna(this)
    N->>N: findNearestAntenna(caller.position)
    N->>A1: isInRange(position)?
    A1-->>N: true
    N->>A1: canAcceptNewCall()?
    A1-->>N: true
    N->>A1: incrementActiveCalls()
    A1-->>C: Connected
    
    C->>N: connectPhoneToAntenna(receiver)
    N->>N: findNearestAntenna(receiver.position)
    N->>A2: isInRange(position)?
    A2-->>N: true
    N->>A2: canAcceptNewCall()?
    A2-->>N: true
    N->>A2: incrementActiveCalls()
    A2-->>R: Connected
    
    Note over C,R: Call in progress (duration seconds)
    
    C->>C: drainBattery(duration)
    R->>R: drainBattery(duration)
    C->>C: simCard.deductCredit(duration)
    
    C->>N: disconnectPhoneFromAntenna(this, A1)
    N->>A1: decrementActiveCalls()
    
    C->>N: disconnectPhoneFromAntenna(receiver, A2)
    N->>A2: decrementActiveCalls()
    
    Note over C,R: Call completed successfully
```

---

## 6. Key Takeaways & Best Practices

### Object-Oriented Design Principles

1. **Think in Objects, Not Procedures**
   - Don't think "how do I make a call?"
   - Think "what does a Phone need to know to make a call?"

2. **Data Hiding is Crucial**
   - Never expose raw data (use getters/setters)
   - Validate all inputs
   - Return copies of mutable objects

3. **Relationships Matter**
   - Composition: "has-a" with strong ownership
   - Aggregation: "uses-a" with weak ownership
   - Association: Simple "knows-about" relationship

4. **Fail Fast, Fail Clearly**
   - Validate at method entry
   - Return meaningful error states
   - Use descriptive error messages

5. **Single Source of Truth**
   - Each piece of data should live in ONE place
   - Example: Battery level in Phone, not in Network
   - Example: Active calls count in Antenna, not Phone

### Java-Specific Best Practices

```java
// ✓ GOOD: Immutable identifier
private final String phoneNumber;

// ✓ GOOD: Defensive copying
public List<Antenna> getAntennas() {
    return new ArrayList<>(antennas);
}

// ✓ GOOD: Synchronized for thread safety
public synchronized boolean incrementActiveCalls() { ... }

// ✓ GOOD: Guard clauses
if (antenna == null) {
    throw new IllegalArgumentException("...");
}

// ✓ GOOD: Clear naming
public boolean canAcceptNewCall() { ... }  // Query method
public boolean incrementActiveCalls() { ... }  // Command method
```

### Testing Strategy

1. **Unit Tests**: Test each class independently
2. **Integration Tests**: Test class interactions
3. **Edge Case Tests**: Boundary conditions
4. **Scenario Tests**: Real-world use cases

---

## 7. Extensions & Improvements

### Possible Enhancements

1. **Handoff Between Antennas**
   - Seamless transfer during moving calls
   - Maintain call without dropping

2. **Priority System**
   - Emergency calls get priority
   - Premium users get better service

3. **Data Calls**
   - SMS messages
   - Internet data transmission
   - Different billing rates

4. **Roaming**
   - Multiple networks
   - Inter-network communication
   - Roaming charges

5. **Call History**
   - Store call records
   - Billing statements
   - Usage analytics

6. **Advanced Battery Model**
   - Variable drain based on signal strength
   - Different drain for standby vs. active

---

## Conclusion

This project demonstrates core OOP concepts:
- **Encapsulation**: Each class manages its own state
- **Abstraction**: Simple interfaces hide complex logic
- **Relationships**: Composition, aggregation, association
- **Responsibility**: Clear separation of concerns

The design is extensible, maintainable, and models a real-world system with appropriate complexity for learning.