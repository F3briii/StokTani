package stoktani

import stoktani.web.StokTaniRoutes

object Main extends cask.Main:
  override def port: Int = 8080
  override def host: String = "0.0.0.0"

  val allRoutes = Seq(StokTaniRoutes())

  @cask.staticFiles("/")
  def staticFileRoutes() = "public"