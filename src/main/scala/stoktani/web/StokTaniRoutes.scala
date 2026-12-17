package stoktani.web

import stoktani.domain.{Barang, BatchStok}
import stoktani.application.{StokTaniService, BarangDenganStok}
import upickle.default.*
import java.time.LocalDate

case class StokTaniRoutes()(implicit cc: castor.Context, log: cask.Logger) extends cask.Routes:

  // Serializer JSON (uPickle) untuk case class & LocalDate
  given ReadWriter[LocalDate] = readwriter[String].bimap[LocalDate](_.toString, LocalDate.parse)
  given ReadWriter[Barang] = macroRW
  given ReadWriter[BatchStok] = macroRW
  given ReadWriter[BarangDenganStok] = macroRW

  // GET /api/barang?q=urea&kategori=Pupuk
  @cask.get("/api/barang")
  def getBarang(q: String = "", kategori: String = ""): cask.Response[String] =
    val hasil = StokTaniService.ambilDaftarBarang(q, kategori)
    cask.Response(write(hasil), headers = Seq("Content-Type" -> "application/json"))

  // GET /api/barang/:kode/batch (untuk melihat rincian batch per barang)
  @cask.get("/api/barang/:kode/batch")
  def getBatchBarang(kode: String): cask.Response[String] =
    val batches = StokTaniService.ambilBatchByBarang(kode)
    cask.Response(write(batches), headers = Seq("Content-Type" -> "application/json"))

  // POST /api/barang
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
      case e: Exception =>
        cask.Response(write(Map("error" -> "Format JSON tidak valid")), statusCode = 400)

  // PUT /api/barang/:kode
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
      case e: Exception =>
        cask.Response(write(Map("error" -> "Format JSON tidak valid")), statusCode = 400)

  // DELETE /api/barang/:kode
  @cask.delete("/api/barang/:kode")
  def deleteBarang(kode: String): cask.Response[String] =
    StokTaniService.hapusBarang(kode) match
      case Right(msg) =>
        cask.Response(write(Map("message" -> msg)), statusCode = 200, headers = Seq("Content-Type" -> "application/json"))
      case Left(err) =>
        cask.Response(write(Map("error" -> err)), statusCode = 404, headers = Seq("Content-Type" -> "application/json"))

  // POST /api/stok-masuk
  @cask.post("/api/stok-masuk")
  def postStokMasuk(request: cask.Request): cask.Response[String] =
    try
      val body       = ujson.read(request.text())
      val kodeBarang = body("kodeBarang").str
      val pemasok    = body("pemasok").str
      val jumlah     = body("jumlah").str // dikirim sebagai string agar diuji pipeline validasi FP

      StokTaniService.catatStokMasuk(kodeBarang, pemasok, jumlah) match
        case Right(batch) =>
          cask.Response(write(batch), statusCode = 201, headers = Seq("Content-Type" -> "application/json"))
        case Left(err) =>
          cask.Response(write(Map("error" -> err)), statusCode = 400, headers = Seq("Content-Type" -> "application/json"))
    catch
      case e: Exception =>
        cask.Response(write(Map("error" -> "Input stok masuk tidak lengkap")), statusCode = 400)


  // GET /api/distribusi
  @cask.get("/api/distribusi")
  def getDistribusi(): cask.Response[String] =
    val daftar = StokTaniService.ambilSemuaDistribusi
    cask.Response(write(daftar), headers = Seq("Content-Type" -> "application/json"))

  // POST /api/distribusi/hitung-fifo
  @cask.post("/api/distribusi/hitung-fifo")
  def postHitungFIFO(request: cask.Request): cask.Response[String] =
    try
      val body          = ujson.read(request.text())
      val kodeBarang    = body("kodeBarang").str
      val jumlahDiminta = body("jumlahDiminta").num.toInt

      StokTaniService.simulasiAlokasiFIFO(kodeBarang, jumlahDiminta) match
        case Right(rincian) =>
          cask.Response(write(rincian), statusCode = 200, headers = Seq("Content-Type" -> "application/json"))
        case Left(err) =>
          cask.Response(write(Map("error" -> err)), statusCode = 400, headers = Seq("Content-Type" -> "application/json"))
    catch
      case _: Exception =>
        cask.Response(write(Map("error" -> "Input simulasi FIFO tidak valid")), statusCode = 400)

  // POST /api/distribusi
  @cask.post("/api/distribusi")
  def postDistribusi(request: cask.Request): cask.Response[String] =
    try
      val body = ujson.read(request.text())
      val penerima = body("penerima").str
      val kodeBarang = body("kodeBarang").str
      val jumlahDiminta = body("jumlahDiminta").num.toInt

      StokTaniService.konfirmasiDistribusi(penerima, kodeBarang, jumlahDiminta) match
        case Right(distribusi) =>
          cask.Response(write(distribusi), statusCode = 201, headers = Seq("Content-Type" -> "application/json"))
        case Left(err) =>
          cask.Response(write(Map("error" -> err)), statusCode = 400, headers = Seq("Content-Type" -> "application/json"))
    catch
      case _: Exception =>
        cask.Response(write(Map("error" -> "Data permintaan distribusi tidak lengkap")), statusCode = 400)

  // PUT /api/distribusi/:id/status
  @cask.put("/api/distribusi/:id/status")
  def putStatusDistribusi(id: String): cask.Response[String] =
    StokTaniService.lanjutkanStatusDistribusi(id) match
      case Right(listBaru) =>
        cask.Response(write(listBaru), statusCode = 200, headers = Seq("Content-Type" -> "application/json"))
      case Left(err) =>
        cask.Response(write(Map("error" -> err)), statusCode = 400, headers = Seq("Content-Type" -> "application/json"))