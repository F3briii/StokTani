package stoktani.domain

import java.time.LocalDate

object StokLogic {

  //pure function
  def totalStokBarang(kodeBarang: String, batches: List[BatchStok]): Int =
    batches.filter(_.kodeBarang == kodeBarang).map(_.jumlah).foldLeft(0)(_ + _)

  //First-Class Function
  val stokMenipis: (Int, Int) => Boolean = (stokTotal, stokMin) => stokTotal <= stokMin
  val hitungNilai: (Int, Double) => Double = (stokTotal, harga) => stokTotal * harga

  //groupBy + foldLeft
  case class RekapKategori(kategori: String, jumlahJenis: Int, totalStok: Int, totalNilai: Double)

  def rekapPerKategori(
    daftarBarang: List[Barang],
    daftarBatch: List[BatchStok],
    fnNilai: (Int, Double) => Double
  ): List[RekapKategori] = daftarBarang.groupBy(_.kategori)
      .map { case (kategori, items) =>
        val totalStok = items.map(b => totalStokBarang(b.kode, daftarBatch)).foldLeft(0)(_ + _)
        val totalNilai = items
          .map(b => fnNilai(totalStokBarang(b.kode, daftarBatch), b.harga))
          .foldLeft(0.0)(_ + _)
        RekapKategori(kategori, items.size, totalStok, totalNilai)
      }
      .toList.sortBy(_.kategori)

  //Function Chaining: filter -> sortBy -> map -> take
  case class InfoBarangKritis(
    kode: String,
    nama: String,
    kategori: String,
    stokSaatIni: Int,
    stokMinimum: Int,
    nilaiPersediaan: Double
  )

  def daftarBarangKritis(
    daftarBarang: List[Barang],
    daftarBatch: List[BatchStok],
    fnKritis: (Int, Int) => Boolean,
    fnNilai: (Int, Double) => Double,
    limit: Int = 10
  ): List[InfoBarangKritis] =
    daftarBarang
      .filter(b => fnKritis(totalStokBarang(b.kode, daftarBatch), b.stokMinimum))
      .sortBy(b => totalStokBarang(b.kode, daftarBatch))
      .map { b =>
        val stok = totalStokBarang(b.kode, daftarBatch)
        InfoBarangKritis(b.kode, b.nama, b.kategori, stok, b.stokMinimum, fnNilai(stok, b.harga))
      }
      .take(limit)
}