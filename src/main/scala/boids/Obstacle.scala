package boids

import cs214.Vector2

object Obstacles:
  val DEFAULT_OBSTACLE_CLASS: BoidClass = BoidClass.BlueTeam
  val DEFAULT_OBSTACLE_FORCE_FACTOR: Float = 1.0

/** Represents a static rectangular obstacle in the boid world.
  *
  * @param position
  *   The center coordinate of the obstacle
  * @param width
  *   the size of the obstacle in the x-coordinates
  * @param height
  *   the size of the obstacle in the y-coordinates
  * @param allowedBoids
  *   the class of boids that don't have to avoid the obstacle
  * @param obstacleForceFactor
  *   factor of the avoidance force caused by the obstacle
  */
case class Obstacle(
    position: Vector2,
    width: Float,
    height: Float,
    allowedBoids: BoidClass = Obstacles.DEFAULT_OBSTACLE_CLASS,
    obstacleForceFactor: Float = Obstacles.DEFAULT_OBSTACLE_FORCE_FACTOR
):
  require(width > 0f && height > 0f, "height and width have to be positive")
