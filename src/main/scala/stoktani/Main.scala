package stoktani

import stoktani.web.StokTaniRoutes

object Main extends cask.MainRoutes:
  override def port: Int = 8080
  override def host: String = "0.0.0.0"

  @cask.get("/")
  def home() =
    val html = scala.io.Source.fromFile("src/main/resources/public/index.html", "UTF-8").mkString
    cask.Response(html, headers = Seq("Content-Type" -> "text/html; charset=utf-8"))

  @cask.staticFiles("/static")
  def staticFiles() = "src/main/resources/public"

  @cask.get("/api/ping")
  def ping() =
    ujson.Obj("status" -> "ok", "pesan" -> "Server StokTani berjalan lancar!")

  // Panggil semua route dari StokTaniRoutes
  override def allRoutes = Seq(this, StokTaniRoutes)

  initialize()
