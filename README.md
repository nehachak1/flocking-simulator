# Team Boids

> A real-time flocking simulation in Scala where red, green and blue teams form their own flocks and steer around obstacles.

## Overview

Boids is a model by Craig Reynolds in which each agent follows a few simple rules, and realistic group movement emerges without a leader. This project extends it with teams and obstacles. Boids flock with their own team, and each obstacle lets one team pass through while pushing the others away.

The simulation runs on a Scala server, and a browser interface draws it and lets you change its settings.

## Features

- **Three teams:** red, green and blue boids, each drawn towards their own team
- **Team-aware obstacles:** rectangles that let one team through and repel the rest
- **Adjustable simulation:** change the speeds, radii, force weights and world limits in the browser
- **Random or preset worlds:** choose the number of boids and randomise their teams, or load a saved scenario
- **Debug mode:** step through the simulation, slow it down, trace paths or compare with a reference

## How It Works

At every step, each boid adds up the forces acting on it, then its speed is kept between a minimum and a maximum.

| Force | Effect | Applies to |
|---|---|---|
| Avoidance | Keeps boids from crowding each other | All nearby boids |
| Cohesion | Pulls a boid towards the centre of its flock | Nearby boids on the same team |
| Alignment | Matches the velocity of neighbours | All nearby boids |
| Containment | Pushes boids back inside the world | World limits |
| Obstacle avoidance | Pushes boids away, more strongly as they get closer | Obstacles that block their team |

For obstacles, the force is based on the nearest point of the rectangle. A boid that ends up inside one is pushed out through the closest edge.

## Tech Stack

Scala 3, sbt, Cask, uPickle, MUnit, JavaScript, HTML Canvas

## How to Run

You need a JDK and [sbt](https://www.scala-sbt.org).

```bash
git clone https://github.com/nehachak1/beep-bop.git
cd beep-bop
sbt run
```

Then open <http://localhost:8080>. Choose a preset or a number of boids, and click **run**. Scroll to zoom and drag to move around.

To see the teams and obstacles in action, try the preset `90_coloredBoidsColoredObstacles`.

Run the tests with:

```bash
sbt test
```

They compare the simulation with saved JSON scenarios, and include a randomised test for collisions with obstacles.

## Project Structure

```text
├── src/main/scala/
│   ├── boids/
│   │   ├── Boid.scala         boids and teams
│   │   ├── BoidLogic.scala    forces and movement
│   │   ├── Obstacle.scala     obstacles
│   │   └── World.scala        world, physics settings and random generation
│   ├── cs214/                 vector and sequence types
│   └── ui/WebServer.scala     web server and JSON API
├── src/main/www/              browser interface
├── src/test/scala/            tests
└── src/test/json/             scenarios
```

## Team

- **Neha Chakraborty:** team-aware obstacle avoidance, JSON support for obstacles in the tests, and documentation with contracts
- **Anja Teuscher:** team and obstacle data model, random world generation and test scenarios
- **Jiří Kučera:** drawing of teams and obstacles, browser controls and obstacle collision tests

## Course Context

Built for **CS-214 Software Construction** at EPFL, starting from the course's Boids lab. See [LICENSE](LICENSE) for the terms on course materials.
