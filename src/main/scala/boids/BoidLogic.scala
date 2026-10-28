package boids
import cs214.{Vector2, BoidSequence}

def boidsWithinRadius(thisBoid: Boid, boids: BoidSequence, radius: Float): BoidSequence =
  boids.filter { 
    currentBoid =>
      val distance = thisBoid.position.distanceTo(currentBoid.position)
      distance < radius
  }

/** Force pushing boids away from each other */
def avoidanceForce(thisBoid: Boid,boidsWithinAvoidanceRadius: BoidSequence): cs214.Vector2 =
  if boidsWithinAvoidanceRadius.isEmpty then Vector2.Zero
  else
    val otherBoid = boidsWithinAvoidanceRadius.head
    val remainingBoids = boidsWithinAvoidanceRadius.tail
    val distance = thisBoid.position.distanceTo(otherBoid.position)

    if distance == 0 then avoidanceForce(thisBoid, remainingBoids)
    else
      val direction = thisBoid.position - otherBoid.position
      val force = direction.normalized * (1 / distance)
      force + avoidanceForce(thisBoid, remainingBoids)

/** Force pushing boids towards each other */
def cohesionForce(thisBoid: Boid, boidsWithinPerceptionRadius: BoidSequence): Vector2 =
  if boidsWithinPerceptionRadius.isEmpty then Vector2.Zero
  else
    val nearbyBoids = boidsWithinPerceptionRadius.filter { boid => 
      val sameClass = (thisBoid.boidClass, boid.boidClass) match
        case (BoidClass.RedTeam, BoidClass.RedTeam) => true
        case (BoidClass.BlueTeam, BoidClass.BlueTeam) => true
        case (BoidClass.GreenTeam, BoidClass.GreenTeam) => true
        case _ => false
      sameClass && boid.position.distanceTo(thisBoid.position) > 0.001F
    }
    val boidCount = nearbyBoids.length  

    if boidCount == 0 then Vector2.Zero
    else
      val totalPosition = nearbyBoids.foldLeftVector2(Vector2.Zero) { (sum, boid) => sum + boid.position}
      val averagePosition = totalPosition / boidCount.toFloat
      averagePosition - thisBoid.position

/** Force pushing boids to align with the direction of their neighbors */
def alignmentForce(thisBoid: Boid, boidsWithinPerceptionRadius: BoidSequence): Vector2 =
  if boidsWithinPerceptionRadius.isEmpty then Vector2.Zero
  else
    val nearbyBoids = boidsWithinPerceptionRadius.filter { boid => boid.position.distanceTo(thisBoid.position) > 0.001F}
    val boidCount = nearbyBoids.length

    if boidCount == 0 then Vector2.Zero
    else
      val totalVelocity = nearbyBoids.foldLeftVector2(Vector2.Zero) { (sum, boid) => sum + boid.velocity}
      val averageVelocity = totalVelocity / boidCount.toFloat
      averageVelocity - thisBoid.velocity

/** Force keeping boids within simulation bounds */
def containmentForce(thisBoid: Boid, limits: BoundingBox): Vector2 = {
  var force = Vector2.Zero
  if (thisBoid.position.x < limits.xmin.toFloat) then force = force + Vector2(1, 0) 
  if (thisBoid.position.x > limits.xmax.toFloat) then force = force + Vector2(-1, 0) 
  if (thisBoid.position.y < limits.ymin.toFloat) then force = force + Vector2(0, 1) 
  if (thisBoid.position.y > limits.ymax.toFloat) then force = force + Vector2(0, -1) 

  force
}

/** Computes repulsion from obstacles the boid is not allowed to pass through.
  * @param thisBoid boid receiving the force
  * @param obstacles obstacles to check
  * @param avoidanceRadius positive distance over which obstacles repel
  * @return the summed obstacle avoidance vector
  */
def obstacleAvoidanceForce(thisBoid: Boid, obstacles: List[Obstacle], avoidanceRadius: Float): Vector2 =
  require(thisBoid != null && obstacles != null)
  require(avoidanceRadius > 0f && avoidanceRadius.isFinite)

  obstacles.foldLeft(Vector2.Zero) { (force, obstacle) =>
    val canPass = (thisBoid.boidClass, obstacle.allowedBoids) match
      case (BoidClass.RedTeam, BoidClass.RedTeam) => true
      case (BoidClass.BlueTeam, BoidClass.BlueTeam) => true
      case (BoidClass.GreenTeam, BoidClass.GreenTeam) => true
      case _ => false

    if canPass then force
    else
      val halfWidth = obstacle.width / 2f
      val halfHeight = obstacle.height / 2f
      val left = obstacle.position.x - halfWidth
      val right = obstacle.position.x + halfWidth
      val top = obstacle.position.y - halfHeight
      val bottom = obstacle.position.y + halfHeight
      val nearest = Vector2(
        math.max(left, math.min(thisBoid.position.x, right)),
        math.max(top, math.min(thisBoid.position.y, bottom))
      )
      val offset = thisBoid.position - nearest
      val distance = offset.norm
      if distance > 0f then 
        if distance >= avoidanceRadius then force
        else
          val strength = obstacle.obstacleForceFactor * (1f - (distance / avoidanceRadius))
          force + offset.normalized * strength
      else
        val distancesToEdges = List(
          (thisBoid.position.x - left, Vector2(-1, 0)), // Left edge
          (right - thisBoid.position.x, Vector2(1, 0)), // Right edge
          (thisBoid.position.y - top, Vector2(0, -1)), // Top edge
          (bottom - thisBoid.position.y, Vector2(0, 1)) // Bottom edge
        )
        val (edgeDistance, outward) = distancesToEdges.minBy(_._1)
        val strength = obstacle.obstacleForceFactor * (1f - math.min(edgeDistance, avoidanceRadius) / avoidanceRadius)
        force + outward * strength
  }.ensuring(result => result != null)

def totalForce(thisBoid: Boid, allBoids: BoidSequence, physics: Physics): Vector2 =
  val withinPerceptionRadius = boidsWithinRadius(thisBoid, allBoids, physics.perceptionRadius)
  val cohere = cohesionForce(thisBoid, withinPerceptionRadius)
  val align = alignmentForce(thisBoid, withinPerceptionRadius)
  val withinAvoidanceRadius = boidsWithinRadius(thisBoid, withinPerceptionRadius, physics.avoidanceRadius)
  val avoid = avoidanceForce(thisBoid, withinAvoidanceRadius)
  val contain = containmentForce(thisBoid, physics.limits)
  val obstacleAvoid = obstacleAvoidanceForce(thisBoid, physics.obstacles, physics.obstacleAvoidanceRadius)
  val total =
    avoid * physics.avoidanceWeight +
      cohere * physics.cohesionWeight +
      align * physics.alignmentWeight +
      contain * physics.containmentWeight + 
      obstacleAvoid
  total

/** Returns the given boid, one tick later */
def tickBoid(thisBoid: Boid, allBoids: BoidSequence, physics: Physics): Boid =
  val nextPosition = thisBoid.position + thisBoid.velocity
  val force = totalForce(thisBoid, allBoids, physics)
  val updatedVelocity = thisBoid.velocity + force
  val speed = updatedVelocity.norm
  val direction = updatedVelocity / speed

  val nextVelocity =
    if speed < physics.minimumSpeed then
      direction * physics.minimumSpeed
    else if speed > physics.maximumSpeed then
      direction * physics.maximumSpeed
    else
      updatedVelocity

  // Added thisBoid.boidClass for correct implementation
  Boid(nextPosition, nextVelocity, thisBoid.boidClass, thisBoid.size)

/** Returns all the given boids, one tick later */
def tickWorld(allBoids: BoidSequence, physics: Physics): BoidSequence =
  if allBoids.isEmpty then allBoids
  else
    allBoids.mapBoid { currentBoid => tickBoid(currentBoid, allBoids, physics)}
