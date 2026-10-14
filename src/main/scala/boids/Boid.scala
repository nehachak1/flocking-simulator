package boids

import cs214.{BoidSequence, Vector2}
import java.awt.Color

object Boids:
  val DEFAULT_SIZE: Float = 1f
  val DEFAULT_COLOR: Color = Color.BLUE

/**
  * Represents the distinct teams.
  * Each team has a specific collor mapping.
  */ 
enum BoidClass:
  case RedTeam
  case GreenTeam
  case BlueTeam
  
  /**
    * Converts the BoidClass to its correponding color. */
  def classToColor: Color = this match
    case RedTeam => Color(255,0,0)
    case GreenTeam => Color (0, 255, 0)
    case BlueTeam => Color(0,0,255)


// Added BoidClass for team-based behaviors
case class Boid(
    position: Vector2,
    velocity: Vector2,
    boidClass: BoidClass,
    size: Float = Boids.DEFAULT_SIZE
    ):
      //Color is automatically determined
      val color: Color = boidClass.classToColor

/**
  * Represents a static rectangular obstacle in the boid world.
  * 
  * @param position The center coordinate of the obstacle
  * @param width the size of the obstacle in the x-coordinates
  * @param height the size of the obstacle in the y-coordinates
  * @param allowedBoids the class of boids that don't have to avoid the obstacle
  */      
case class Obstacle(
  position: Vector2,
  width: Float,
  height: Float,
  allowedBoids: BoidClass
  // we could add a random attraction / avoidance factor
): 
  require(width > 0f && height >0f, "height and width have to be positive")
  val color: Color = allowedBoids.classToColor