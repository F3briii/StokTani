package stoktani.web

import stoktani.domain.{Barang, BatchStok}
import stoktani.application.{StokTaniService, BarangDenganStok}
import upickle.default.*
import java.time.LocalDate

case class StokTaniRoutes()(implicit cc: castor.Context, log: cask.Logger) extends cask.Routes:

  given ReadWriter[LocalDate] = readwriter[String].bimap[LocalDate](_.toString, LocalDate.parse)
  given ReadWriter[Barang] = macroRW
  given ReadWriter[BatchStok] = macroRW
  given ReadWriter[BarangDenganStok] = macroRW

  @cask.get("/api/barang")
  def getBarang(q: String = "", kategori: String = ""): cask.Response[String] =
    val hasil = StokTaniService.ambilDaftarBarang(q, kategori)
    cask.Response(write(hasil), headers = Seq("Content-Type" -> "application/json"))

  @cask.get("/api/barang/:kode/batch")
  def getBatchBarang(kode: String): cask.Response[String] =
    val batches = StokTaniService.ambilBatchByBarang(kode)
    cask.Response(write(batches), headers = Seq("Content-Type" -> "application/json"))

  @cask.post("/api/barang")
  def postBarang(request: cask.Request): cask.Response[String] =
    try
      val barangBaru = read[Barang](request.text())
      StokTaniService.tambahBarang(barangBaru) match
        case Right(b) =>
          cask.Response(write(b), statusCode = 201, headers = Seq("Content-Type" -> "application/json"))
        case Left(err) =>
          cask.Response(write(Map("error" -> err)), statusCode = 400, headers = Seq("Content-Type" -> "application/json"))
    catch
      case _: Exception =>
        cask.Response(write(Map("error" -> "Format JSON tidak valid")), statusCode = 400)

  @cask.put("/api/barang/:kode")
  def putBarang(kode: String, request: cask.Request): cask.Response[String] =
    try
      val dataUpdate = read[Barang](request.text())
      StokTaniService.ubahBarang(kode, dataUpdate) match
        case Right(b) =>
          cask.Response(write(b), statusCode = 200, headers = Seq("Content-Type" -> "application/json"))
        case Left(err) =>
          cask.Response(write(Map("error" -> err)), statusCode = 404, headers = Seq("Content-Type" -> "application/json"))
    catch
      case _: Exception =>
        cask.Response(write(Map("error" -> "Format JSON tidak valid")), statusCode = 400)

  @cask.delete("/api/barang/:kode")
  def deleteBarang(kode: String): cask.Response[String] =
    StokTaniService.hapusBarang(kode) match
      case Right(msg) =>
        cask.Response(write(Map("message" -> msg)), statusCode = 200, headers = Seq("Content-Type" -> "application/json"))
      case Left(err) =>
        cask.Response(write(Map("error" -> err)), statusCode = 404, headers = Seq("Content-Type" -> "application/json"))

  @cask.post("/api/stok-masuk")
  def postStokMasuk(request: cask.Request): cask.Response[String] =
    try
      val body       = ujson.read(request.text())
      val kodeBarang = body("kodeBarang").str
      val pemasok    = body("pemasok").str
      val jumlah     = body("jumlah").str

      StokTaniService.catatStokMasuk(kodeBarang, pemasok, jumlah) match
        case Right(batch) =>
          cask.Response(write(batch), statusCode = 201, headers = Seq("Content-Type" -> "application/json"))
        case Left(err) =>
          cask.Response(write(Map("error" -> err)), statusCode = 400, headers = Seq("Content-Type" -> "application/json"))
    catch
      case _: Exception =>
        cask.Response(write(Map("error" -> "Input stok masuk tidak lengkap")), statusCode = 400)

  initialize()