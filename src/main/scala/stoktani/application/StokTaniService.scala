package stoktani.application

import stoktani.domain.*
import stoktani.repository.InMemoryRepository

object StokTaniService {

  case class RingkasanDashboard(
    totalJenisBarang: Int,
    jumlahStokMenipis: Int,
    distribusiDiproses: Int,
    peringatanStok: List[StokLogic.InfoBarangKritis],
    stokPerKategori: List[StokLogic.RekapKategori]
  )

  case class LaporanPersediaan(
    periode: String,
    totalNilaiPersediaan: Double,
    rekapKategori: List[StokLogic.RekapKategori],
    barangKritis: List[StokLogic.InfoBarangKritis]
  )

  def getDashboardData(): RingkasanDashboard =
    val barang = InMemoryRepository.getAllBarang
    val batch = InMemoryRepository.getAllBatch
    val distribusi = InMemoryRepository.getAllDistribusi

    val kritis = StokLogic.daftarBarangKritis(barang, batch, StokLogic.stokMenipis, StokLogic.hitungNilai)
    val perKategori = StokLogic.rekapPerKategori(barang, batch, StokLogic.hitungNilai)
    val diproses = distribusi.count(_.status == "Diproses")

    RingkasanDashboard(
      totalJenisBarang = barang.size,
      jumlahStokMenipis = kritis.size,
      distribusiDiproses = diproses,
      peringatanStok = kritis,
      stokPerKategori = perKategori
    )

  def getLaporanData(periode: String): LaporanPersediaan =
    val barang = InMemoryRepository.getAllBarang
    val batch = InMemoryRepository.getAllBatch

    val rekap = StokLogic.rekapPerKategori(barang, batch, StokLogic.hitungNilai)
    val kritis = StokLogic.daftarBarangKritis(barang, batch, StokLogic.stokMenipis, StokLogic.hitungNilai)
    val totalNilai = rekap.map(_.totalNilai).foldLeft(0.0)(_ + _)

    LaporanPersediaan(
      periode = periode,
      totalNilaiPersediaan = totalNilai,
      rekapKategori = rekap,
      barangKritis = kritis
    )
}