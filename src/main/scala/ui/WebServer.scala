package ui

// Needed because cask.MainRoutes is not open
import language.adhocExtensions

import cs214.*
import boids.*

import upickle.default.*
import java.awt.Color

object WebServer extends cask.MainRoutes:
  override def host: String = sys.env.getOrElse("CS214_HOST", "127.0.0.1")
  override def port: Int = sys.env.get("CS214_PORT").map(_.toInt).getOrElse(8080)

  /** Paths where the static content served by the server is stored */
  private val WEB_STATIC_PATH = "src/main/www"
  private def HTML_STATIC_FILE =
    cask.model.StaticFile(WEB_STATIC_PATH + "/boids.html", Seq("Content-Type" -> "text/html"))
  private val TEST_CASES_STATIC_PATH = "src/test/json"

  /** Int color to hex string and converse because only hex strings are
    * exchanged
    */
  private def rgbToHex(rgb: Int): String =
    "#%06X".format(rgb & 0xffffff)
  private def hexToRgb(hex: String): Int =
    Integer.parseInt(hex.stripPrefix("#"), 16)

  @upickle.implicits.serializeDefaults(true)
  case class BoidData(
      x: Float,
      y: Float,
      vx: Float,
      vy: Float,
      size: Float = Boids.DEFAULT_SIZE,
      boidClass: BoidClass = Boids.DEFAULT_BOID_CLASS,
      rgbHex: String = rgbToHex(Boids.DEFAULT_BOID_CLASS.classToColor.getRGB())
  ) derives ReadWriter

  case class ObstacleData(
      position_x: Float,
      position_y: Float,
      width: Float,
      height: Float,
      allowedBoids: BoidClass = Obstacles.DEFAULT_OBSTACLE_CLASS,
      rgbHex: String = rgbToHex(
        Obstacles.DEFAULT_OBSTACLE_CLASS.classToColor.getRGB()
      ),
      obstacleForceFactor: Float = Obstacles.DEFAULT_OBSTACLE_FORCE_FACTOR
  ) derives ReadWriter

  case class Config(initialBoids: BoidSequence, physics: Physics)
      derives ReadWriter
  case class Update(elapsedMs: Double, boids: BoidSequence) derives ReadWriter

  // BoidSequence – JSON reader and writer (upickle)
  given boidSeqRW: ReadWriter[BoidSequence] =
    readwriter[Seq[BoidData]].bimap[BoidSequence](
      boidSeq =>
        def rec(acc: Seq[BoidData], remaining: BoidSequence): Seq[BoidData] = remaining match
          case BoidCons(head, tail) =>
            rec(
              BoidData(
                head.position.x,
                head.position.y,
                head.velocity.x,
                head.velocity.y,
                head.size,
                head.boidClass,
                rgbToHex(head.boidClass.classToColor.getRGB()),
              ) +: acc,
              tail
            )
          case BoidNil() => acc
        rec(Nil, boidSeq)
      ,
      dataSeq =>
        def rec(acc: BoidSequence, remaining: Seq[BoidData]): BoidSequence = remaining match
          case head :: tail => rec(
              BoidCons(
                new Boid(Vector2(head.x, head.y), Vector2(head.vx, head.vy), head.boidClass, head.size),
                acc
              ),
              tail
            )
          case Nil => acc
        rec(BoidNil(), dataSeq)
    )
  given vector2RW: upickle.default.ReadWriter[Vector2] = upickle.default.macroRW
  given obstacleRW: upickle.default.ReadWriter[Obstacle] =
    readwriter[ObstacleData].bimap[Obstacle](
      obstacle =>
        ObstacleData(
          obstacle.position.x,
          obstacle.position.y,
          obstacle.width,
          obstacle.height,
          obstacle.allowedBoids,
          rgbToHex(obstacle.allowedBoids.classToColor.getRGB()),
          obstacle.obstacleForceFactor
        ),
      obstacleData =>
        Obstacle(
          Vector2(obstacleData.position_x, obstacleData.position_y),
          obstacleData.width,
          obstacleData.height,
          obstacleData.allowedBoids,
          obstacleData.obstacleForceFactor
        )
    )
  given physicsRW: upickle.default.ReadWriter[Physics] = upickle.default.macroRW
  given boundingBoxRW: upickle.default.ReadWriter[BoundingBox] = upickle.default.macroRW

  var world: World = World(Physics.default)
  var boids: BoidSequence = cs214.BoidNil()

  // Added SingleColor attribute
  def initializeRandom(physics: Physics, boidsCount: Int, singleColor: Boolean) = synchronized {
    world = World(physics)
    boids = World.createRandom(boidsCount, physics, singleColor)
  }

  def initializeWith(physics: Physics, initialBoids: BoidSequence) = synchronized {
    world = World(physics)
    boids = initialBoids
  }

  def update = synchronized {
    boids = world.tick(boids)
  }

  def withTimer[T](body: => T): (Double, T) =
    val start = System.nanoTime()
    val result = body
    val elapsedMs = (System.nanoTime() - start) / 1e6
    (elapsedMs, result)

  @cask.get("/")
  def getIndexFile() = HTML_STATIC_FILE

  @cask.staticFiles("/src")
  def webStaticFiles() = WEB_STATIC_PATH

  @cask.staticFiles("/testCase")
  def testCaseStaticFileRoute() = TEST_CASES_STATIC_PATH

  @cask.getJson("/get")
  def getStep() =
    val (time, _) = withTimer(update)
    Update(time, boids)

  @cask.getJson("/testCases")
  def getTestCases() = os.list(os.pwd / "src" / "test" / "json").map(_.baseName)

  @cask.postJson("/initializeRandom")
  def postInitializeRandom(boidsCount: Int, physics: Physics) =
    initializeRandom(physics, boidsCount, false)
    Config(boids, world.physics)

  /** Initializes a random world whose boids all use the default team.
    * @param boidsCount number of boids to create
    * @param physics parameters for the initialized world
    * @return the initialized boids and physics configuration
    */
  @cask.postJson("/initializeRandomSingleColor")
  def postInitializeRandomSingleColor(boidsCount: Int, physics: Physics) =
    require(boidsCount >= 0 && physics != null)
    initializeRandom(physics, boidsCount, true)
    Config(boids, world.physics)

  @cask.postJson("/initializeWith")
  def postInitializeWith(initialBoids: BoidSequence, physics: Physics) =
    initializeWith(physics, initialBoids)
    Config(initialBoids, physics)

  initialize()
