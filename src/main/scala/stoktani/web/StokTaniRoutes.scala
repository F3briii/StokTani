package stoktani.web

import stoktani.domain.{Barang, BatchStok, Distribusi, AlokasiBatch}
import stoktani.application.{StokTaniService, BarangDenganStok}
import upickle.default.*
import java.time.LocalDate

case class StokTaniRoutes()(implicit cc: castor.Context, log: cask.Logger) extends cask.Routes:

  given localDateRW: ReadWriter[LocalDate]               = readwriter[String].bimap[LocalDate](_.toString, LocalDate.parse)
  given barangRW: ReadWriter[Barang]                     = macroRW[Barang]
  given batchStokRW: ReadWriter[BatchStok]               = macroRW[BatchStok]
  given barangDenganStokRW: ReadWriter[BarangDenganStok] = macroRW[BarangDenganStok]
  given alokasiBatchRW: ReadWriter[AlokasiBatch]         = macroRW[AlokasiBatch]
  given distribusiRW: ReadWriter[Distribusi]             = macroRW[Distribusi]

  //DATA BARANG & STOK MASUK

  @cask.get("/api/barang")
  def getBarang(q: String = "", kategori: String = ""): cask.Response[String] =
    val hasil = StokTaniService.ambilDaftarBarang(q, kategori)
    cask.Response(write(hasil), statusCode = 200, headers = Seq("Content-Type" -> "application/json"))

  @cask.get("/api/barang/:kode/batch")
  def getBatchBarang(kode: String): cask.Response[String] =
    val batches = StokTaniService.ambilBatchByBarang(kode)
    cask.Response(write(batches), statusCode = 200, headers = Seq("Content-Type" -> "application/json"))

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
        cask.Response(write(Map("error" -> "Format JSON tidak valid")), statusCode = 400, headers = Seq("Content-Type" -> "application/json"))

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
        cask.Response(write(Map("error" -> "Format JSON tidak valid")), statusCode = 400, headers = Seq("Content-Type" -> "application/json"))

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
        cask.Response(write(Map("error" -> "Input stok masuk tidak lengkap")), statusCode = 400, headers = Seq("Content-Type" -> "application/json"))

  //DISTRIBUSI & FIFO

  @cask.get("/api/distribusi")
  def getDistribusi(): cask.Response[String] =
    val daftar = StokTaniService.ambilSemuaDistribusi
    cask.Response(
      write(daftar)(using SeqLikeWriter[List, Distribusi](using distribusiRW)),
      statusCode = 200,
      headers = Seq("Content-Type" -> "application/json")
    )

  @cask.post("/api/distribusi/hitung-fifo")
  def postHitungFIFO(request: cask.Request): cask.Response[String] =
    try
      val body          = ujson.read(request.text())
      val kodeBarang    = body("kodeBarang").str
      val jumlahDiminta = body("jumlahDiminta").num.toInt

      StokTaniService.simulasiAlokasiFIFO(kodeBarang, jumlahDiminta) match
        case Right(rincian) =>
          cask.Response(
            write(rincian)(using SeqLikeWriter[List, AlokasiBatch](using alokasiBatchRW)),
            statusCode = 200,
            headers = Seq("Content-Type" -> "application/json")
          )
        case Left(err) =>
          cask.Response(write(Map("error" -> err)), statusCode = 400, headers = Seq("Content-Type" -> "application/json"))
    catch
      case _: Exception =>
        cask.Response(write(Map("error" -> "Input simulasi FIFO tidak valid")), statusCode = 400, headers = Seq("Content-Type" -> "application/json"))

  @cask.post("/api/distribusi")
  def postDistribusi(request: cask.Request): cask.Response[String] =
    try
      val body          = ujson.read(request.text())
      val penerima      = body("penerima").str
      val kodeBarang    = body("kodeBarang").str
      val jumlahDiminta = body("jumlahDiminta").num.toInt

      StokTaniService.konfirmasiDistribusi(penerima, kodeBarang, jumlahDiminta) match
        case Right(distribusi) =>
          cask.Response(
            write(distribusi)(using distribusiRW),
            statusCode = 201,
            headers = Seq("Content-Type" -> "application/json")
          )
        case Left(err) =>
          cask.Response(write(Map("error" -> err)), statusCode = 400, headers = Seq("Content-Type" -> "application/json"))
    catch
      case _: Exception =>
        cask.Response(write(Map("error" -> "Data permintaan distribusi tidak lengkap")), statusCode = 400, headers = Seq("Content-Type" -> "application/json"))

  @cask.put("/api/distribusi/:id/status")
  def putStatusDistribusi(id: String): cask.Response[String] =
    StokTaniService.lanjutkanStatusDistribusi(id) match
      case Right(listBaru) =>
        cask.Response(
          write(listBaru)(using SeqLikeWriter[List, Distribusi](using distribusiRW)),
          statusCode = 200,
          headers = Seq("Content-Type" -> "application/json")
        )
      case Left(err) =>
        cask.Response(write(Map("error" -> err)), statusCode = 400, headers = Seq("Content-Type" -> "application/json"))

  //DASHBOARD & LAPORAN

  @cask.get("/api/dashboard")
  def getDashboard(): cask.Response[String] =
    val data = StokTaniService.getDashboardData()
    val json = ujson.Obj(
      "totalJenisBarang"   -> data.totalJenisBarang,
      "jumlahStokMenipis"  -> data.jumlahStokMenipis,
      "distribusiDiproses" -> data.distribusiDiproses,
      "peringatanStok" -> ujson.Arr.from(data.peringatanStok.map(k =>
        ujson.Obj(
          "kode"        -> k.kode,
          "nama"        -> k.nama,
          "kategori"    -> k.kategori,
          "stokSaatIni" -> k.stokSaatIni,
          "stokMinimum" -> k.stokMinimum
        )
      )),
      "stokPerKategori" -> ujson.Arr.from(data.stokPerKategori.map(r =>
        ujson.Obj(
          "kategori"    -> r.kategori,
          "jumlahJenis" -> r.jumlahJenis,
          "totalStok"   -> r.totalStok,
          "totalNilai"  -> r.totalNilai
        )
      ))
    )
    cask.Response(json.render(), statusCode = 200, headers = Seq("Content-Type" -> "application/json"))

  @cask.get("/api/laporan")
  def getLaporan(periode: String = "Semua Periode"): cask.Response[String] =
    val data = StokTaniService.getLaporanData(periode)
    val json = ujson.Obj(
      "periode"              -> data.periode,
      "totalNilaiPersediaan" -> data.totalNilaiPersediaan,
      "rekapKategori" -> ujson.Arr.from(data.rekapKategori.map(r =>
        ujson.Obj(
          "kategori"    -> r.kategori,
          "jumlahJenis" -> r.jumlahJenis,
          "totalStok"   -> r.totalStok,
          "totalNilai"  -> r.totalNilai
        )
      )),
      "barangKritis" -> ujson.Arr.from(data.barangKritis.map(k =>
        ujson.Obj(
          "kode"            -> k.kode,
          "nama"            -> k.nama,
          "kategori"        -> k.kategori,
          "stokSaatIni"     -> k.stokSaatIni,
          "stokMinimum"     -> k.stokMinimum,
          "nilaiPersediaan" -> k.nilaiPersediaan
        )
      ))
    )
    cask.Response(json.render(), statusCode = 200, headers = Seq("Content-Type" -> "application/json"))

  initialize()