```mermaid
classDiagram
    %% Helper Class
    class Point2D {
        -double x
        -double y
        +Point2D(x, y)
        +getX() double
        +getY() double
        +setX(x) void
        +setY(y) void
        +distanceTo(Point2D) double
        +distanceTo(x, y) double
        +toString() String
    }
    
    %% SimCard Class
    class SimCard {
        -String phoneNumber
        -boolean isActive
        -double creditBalance
        -COST_PER_SECOND double
        +SimCard(phoneNumber, initialCredit)
        +getPhoneNumber() String
        +isActive() boolean
        +getCreditBalance() double
        +activate() void
        +deactivate() void
        +hasCredit(duration) boolean
        +deductCredit(duration) boolean
        +addCredit(amount) void
        +toString() String
    }
    
    %% Antenna Class
    class Antenna {
        -String antennaId
        -Point2D position
        -double coverageRadius
        -int maxCapacity
        -int activeCallsCount
        +Antenna(id, x, y, radius, capacity)
        +getAntennaId() String
        +getPosition() Point2D
        +getCoverageRadius() double
        +getMaxCapacity() int
        +getActiveCallsCount() int
        +setCoverageRadius(radius) void
        +isInRange(x, y) boolean
        +isInRange(Point2D) boolean
        +getDistance(x, y) double
        +getDistance(Point2D) double
        +canAcceptNewCall() boolean
        +incrementActiveCalls() boolean
        +decrementActiveCalls() boolean
        +hasOverlappingCoverage(Antenna) boolean
        +toString() String
    }
    
    %% Network Class
    class Network {
        -String networkName
        -List~Antenna~ antennas
        +Network(name)
        +getNetworkName() String
        +getAntennas() List~Antenna~
        +getAntennaCount() int
        +addAntenna(Antenna) boolean
        +findNearestAntenna(x, y) Antenna
        +findNearestAntenna(Point2D) Antenna
        +isInCoverage(x, y) boolean
        +isInCoverage(Point2D) boolean
        +connectPhoneToAntenna(Phone) Antenna
        +disconnectPhoneFromAntenna(Phone, Antenna) void
        +toString() String
    }
    
    %% Phone Class
    class Phone {
        -String phoneId
        -double batteryLevel
        -Point2D position
        -SimCard simCard
        -boolean onCall
        -Antenna connectedAntenna
        -MIN_BATTERY_FOR_CALL double
        -BATTERY_DRAIN_PER_SECOND double
        +Phone(id, battery, x, y)
        +getPhoneId() String
        +getBatteryLevel() double
        +getPosition() Point2D
        +getSimCard() SimCard
        +isOnCall() boolean
        +getConnectedAntenna() Antenna
        +setBatteryLevel(level) void
        +installSimCard(SimCard) void
        +removeSimCard() void
        +moveTo(x, y) void
        +isCharged() boolean
        -drainBattery(duration) void
        +canMakeCall(Network, duration) boolean
        +canReceiveCall(Network) boolean
        +makeCall(Phone, Network, duration) boolean
        +makeMovingCall(Phone, Network, Point2D[]) boolean
        +receiveCall(Phone, Network) boolean
        +endCall() void
        +toString() String
    }
    
    %% Relationships
    
    %% Composition: Phone has-a SimCard (strong ownership)
    Phone "1" *-- "0..1" SimCard : has >
    
    %% Composition: Phone and Antenna use Point2D
    Phone "1" *-- "1" Point2D : position
    Antenna "1" *-- "1" Point2D : position
    
    %% Association: Phone connects to Antenna (temporary)
    Phone "0..*" --> "0..1" Antenna : connectedTo >
    
    %% Aggregation: Network aggregates Antennas (weak ownership)
    Network "1" o-- "0..*" Antenna : manages >
    
    %% Association: Phone interacts with Network
    Phone "0..*" ..> "1" Network : uses >
    
    %% Notes explaining relationships
    note for Phone "Central class that orchestrates\ncommunication between all\nother components"
    
    note for SimCard "Immutable phone number\nManages billing state\nIndependent lifecycle"
    
    note for Antenna "Manages local coverage\nEnforces capacity limits\nAtomic operations"
    
    note for Network "Routes connections\nEnforces connectivity rules\nCoordinates infrastructure"
    
    note for Point2D "Helper class for\n2D coordinate management\nDistance calculations"
```
