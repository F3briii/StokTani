package stoktani.domain

import java.time.LocalDate

case class Barang(
  kode: String,
  nama: String,
  kategori: String,
  satuan: String,
  stokMinimum: Int,
  harga: Double
)

case class BatchStok(
  kodeBatch: String,
  kodeBarang: String,
  pemasok: String,
  jumlahMasuk: Int,
  jumlahTersisa: Int,
  tanggalMasuk: LocalDate
)

case class Distribusi(
  kodeDistribusi: String,
  kodeBarang: String,
  tujuan: String,
  jumlah: Int,
  status: String,
  tanggal: LocalDate
)