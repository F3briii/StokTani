package stoktani.web

import stoktani.application.StokTaniService

object StokTaniRoutes extends cask.Routes {

  @cask.get("/api/dashboard")
  def dashboard() = {
    val data = StokTaniService.getDashboardData()
    ujson.Obj(
      "totalJenisBarang" -> data.totalJenisBarang,
      "jumlahStokMenipis" -> data.jumlahStokMenipis,
      "distribusiDiproses" -> data.distribusiDiproses,
      "peringatanStok" -> ujson.Arr.from(data.peringatanStok.map(k =>
        ujson.Obj(
          "kode" -> k.kode,
          "nama" -> k.nama,
          "kategori" -> k.kategori,
          "stokSaatIni" -> k.stokSaatIni,
          "stokMinimum" -> k.stokMinimum
        )
      )),
      "stokPerKategori" -> ujson.Arr.from(data.stokPerKategori.map(r =>
        ujson.Obj(
          "kategori" -> r.kategori,
          "jumlahJenis" -> r.jumlahJenis,
          "totalStok" -> r.totalStok,
          "totalNilai" -> r.totalNilai
        )
      ))
    )
  }

  @cask.get("/api/laporan")
  def laporan(periode: String = "Semua Periode") = {
    val data = StokTaniService.getLaporanData(periode)
    ujson.Obj(
      "periode" -> data.periode,
      "totalNilaiPersediaan" -> data.totalNilaiPersediaan,
      "rekapKategori" -> ujson.Arr.from(data.rekapKategori.map(r =>
        ujson.Obj(
          "kategori" -> r.kategori,
          "jumlahJenis" -> r.jumlahJenis,
          "totalStok" -> r.totalStok,
          "totalNilai" -> r.totalNilai
        )
      )),
      "barangKritis" -> ujson.Arr.from(data.barangKritis.map(k =>
        ujson.Obj(
          "kode" -> k.kode,
          "nama" -> k.nama,
          "kategori" -> k.kategori,
          "stokSaatIni" -> k.stokSaatIni,
          "stokMinimum" -> k.stokMinimum,
          "nilaiPersediaan" -> k.nilaiPersediaan
        )
      ))
    )
  }

  initialize()
}