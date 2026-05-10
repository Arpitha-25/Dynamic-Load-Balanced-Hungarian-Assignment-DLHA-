# DLHA – Dynamic Load-Balanced Hungarian Assignment
### Intelligent Food Delivery Optimization · DAA Project

---

## Overview

This project implements the **Dynamic Load-Balanced Hungarian Assignment (DLHA)** algorithm for real-time food delivery optimization. It features a fully animated Java Swing visualization showing live agent-order matching using the classic Hungarian Algorithm extended with:

- **Multi-objective cost function:** `Cost(aᵢ, oⱼ) = α·D + β·L + γ·R`
- **Dynamic partial reallocation:** O(k³) recomputation on subsets
- **Time-window batch processing**
- **Load balancing** across agents

---

## Project Structure

```
dlha/
├── src/main/java/dlha/
│   ├── model/
│   │   ├── Agent.java          # Delivery agent with position, load, status
│   │   └── Order.java          # Customer order with pickup/delivery locations
│   ├── algorithm/
│   │   ├── HungarianAlgorithm.java   # Classic O(n³) optimal matching
│   │   └── DLHAAssigner.java         # DLHA with cost function & reallocation
│   ├── simulation/
│   │   └── SimulationEngine.java     # Tick-based simulation loop
│   └── ui/
│       ├── MainWindow.java           # Main JFrame, layout, animation loop
│       ├── MapPanel.java             # Animated delivery map canvas
│       ├── StatsPanel.java           # Live KPI cards + sparkline charts
│       ├── EventLogPanel.java        # Scrolling assignment event log
│       └── ControlPanel.java         # Buttons, sliders, weight tuning
├── run.sh          # Linux/macOS build & run
├── run.bat         # Windows build & run
└── README.md
```

---

## Requirements

- **Java JDK 11 or higher** (not just JRE – needs `javac`)
- No external dependencies – pure Java + Swing

### Installing JDK

| Platform | Command |
|----------|---------|
| Ubuntu/Debian | `sudo apt install default-jdk` |
| Fedora/RHEL | `sudo dnf install java-latest-openjdk-devel` |
| macOS (Homebrew) | `brew install openjdk` |
| Windows | Download from [adoptium.net](https://adoptium.net) |

---

## Build & Run

### Linux / macOS
```bash
chmod +x run.sh
./run.sh
```

### Windows
```
run.bat
```

### Manual (any platform)
```bash
# 1. Compile
find src -name "*.java" | xargs javac -d out/classes/

# 2. Package
echo "Main-Class: dlha.ui.MainWindow" > MANIFEST.MF
jar cfm DLHA.jar MANIFEST.MF -C out/classes/ .

# 3. Run
java -jar DLHA.jar
```

---

## UI Guide

| Panel | Description |
|-------|-------------|
| **Left** | Control panel: Start/Pause/Reset, order rate slider, cost weight tuners |
| **Center** | Animated map – orange pins = restaurants (pickup), purple diamonds = customers (delivery), colored circles = agents |
| **Right-top** | Live KPI cards + delivery history sparkline + agent status table |
| **Right-bottom** | Real-time event log showing every assignment, pickup, and delivery |
| **Bottom bar** | Algorithm complexity badges |

### Map Legend
- 🟠 **Orange pin (R)** – Restaurant / pickup location  
- 🟣 **Purple diamond (D)** – Customer / delivery location  
- 🟢 **Green ring** – Agent is IDLE  
- 🟡 **Yellow ring** – Agent EN ROUTE to pickup  
- 🔴 **Red ring** – Agent DELIVERING  
- **Color bar above agent** – Current load (green → yellow → red)

---

## Algorithm Details

### Cost Function
```
Cost(aᵢ, oⱼ) = α · D + β · L + γ · R

D = dist(agent_pos, order_pickup) / max_dist    [distance]
L = agent.currentLoad / agent.maxCapacity        [load ratio]
R = min(1, order.age / order.maxDelay)           [delay risk]
```

Weights α, β, γ are tunable via sliders (they auto-normalize to sum = 1).

### Full Batch Assignment (every 2.5s)
1. Build n×m cost matrix for all available agents × pending orders
2. Solve with Hungarian Algorithm → O(n³)
3. Apply assignments; agents begin moving to pickup

### Partial Reallocation (urgent orders)
1. Select k=4 nearest agents to the urgent order  
2. Apply Hungarian on k×1 sub-problem → O(k³), k ≪ n
3. Immediately assign without full recomputation

### Complexity Summary
| Method | Complexity |
|--------|-----------|
| Nearest-agent greedy | O(nm) |
| Full Hungarian batch | O(n³) |
| DLHA partial realloc | O(k³), k ≪ n |

---

## Extending the Project

- **Add more agents:** Change `numAgents` in `SimulationEngine.initAgents()`
- **Change map size:** Modify `MAP_W` / `MAP_H` in `SimulationEngine`
- **Tune weights programmatically:** Call `engine.getAssigner().setWeights(α, β, γ)`
- **Add traffic simulation:** Multiply `D` by a road congestion factor in `DLHAAssigner.computeCost()`
- **Persist stats:** Hook into `engine.setOnDeliver()` and write to CSV

---

*Built for Design & Analysis of Algorithms (DAA) coursework.*
