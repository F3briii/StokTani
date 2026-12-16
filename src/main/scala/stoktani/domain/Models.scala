package stoktani.domain

import java.time.LocalDate

case class Barang(
  kode: String,
  nama: String,
  kategori: String,
  stokMinimum: Int,
  harga: Double
)

case class BatchStok(
  idBatch: String,
  kodeBarang: String,
  jumlah: Int,
  tanggalMasuk: LocalDate,
  pemasok: String
)

case class Distribusi(
  idDistribusi: String,
  penerima: String,
  kodeBarang: String,
  jumlah: Int,
  status: String
)
case class Barang(id : string, nama : string, kategori : string, satuan : string, stokMinimum : string, harga : double)

