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
  kodeBatch: String,
  kodeBarang: String,
  pemasok: String,
  jumlahMasuk: Int,
  jumlahTersisa: Int,
  tanggalMasuk: LocalDate
)

case class AlokasiBatch(
  kodeBatch: String,
  jumlahDiambil: Int
)

case class Distribusi(
  idDistribusi: String,
  penerima: String,
  kodeBarang: String,
  jumlahDiminta: Int,
  rincianBatch: List[AlokasiBatch],
  status: String,
  tanggalDistribusi: LocalDate
)