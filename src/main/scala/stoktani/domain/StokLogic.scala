package stoktani.domain

import java.time.LocalDate

object StokLogic:

  //DATA BARANG & STOK MASUK

  def hitungTotalStok(kodeBarang: String, batches: List[BatchStok]): Int =
    batches
      .filter(_.kodeBarang == kodeBarang)
      .foldLeft(0)((akumulasi, batch) => akumulasi + batch.jumlahTersisa)

  def saringBarang(daftar: List[Barang], predikat: Barang => Boolean): List[Barang] =
    daftar.filter(predikat)

  def filterNama(kataKunci: String): Barang => Boolean =
    b => kataKunci.trim.isEmpty || b.nama.toLowerCase.contains(kataKunci.trim.toLowerCase)

  def filterKategori(kategori: String): Barang => Boolean =
    b => kategori.trim.isEmpty || kategori.equalsIgnoreCase("Semua") || b.kategori.equalsIgnoreCase(kategori)

  def tambahBarangBaru(daftar: List[Barang], barangBaru: Barang): Either[String, List[Barang]] =
    if barangBaru.kode.trim.isEmpty then
      Left("Kode barang tidak boleh kosong.")
    else if daftar.exists(_.kode.equalsIgnoreCase(barangBaru.kode)) then
      Left(s"Kode barang '${barangBaru.kode}' sudah terdaftar.")
    else if barangBaru.nama.trim.isEmpty then
      Left("Nama barang tidak boleh kosong.")
    else
      Right(daftar :+ barangBaru)

  def perbaruiBarang(daftar: List[Barang], kode: String, barangUpdate: Barang): Either[String, List[Barang]] =
    val indeks = daftar.indexWhere(_.kode.equalsIgnoreCase(kode))
    if indeks < 0 then
      Left(s"Barang dengan kode '$kode' tidak ditemukan.")
    else if barangUpdate.nama.trim.isEmpty then
      Left("Nama barang tidak boleh kosong.")
    else
      val dataFinal = barangUpdate.copy(kode = daftar(indeks).kode)
      Right(daftar.updated(indeks, dataFinal))

  def hapusBarangByKode(daftar: List[Barang], kode: String): Either[String, List[Barang]] =
    if !daftar.exists(_.kode.equalsIgnoreCase(kode)) then
      Left(s"Barang dengan kode '$kode' tidak ditemukan.")
    else
      Right(daftar.filterNot(_.kode.equalsIgnoreCase(kode)))

  def validasiJumlahMasuk(jumlahStr: String): Either[String, Int] =
    jumlahStr.trim.toIntOption match
      case Some(n) if n > 0 => Right(n)
      case _                => Left("Jumlah stok masuk harus berupa angka bulat lebih dari 0.")

  def buatBatchBaru(
    batchLama: List[BatchStok],
    kodeBarang: String,
    pemasok: String,
    jumlah: Int,
    tanggal: LocalDate
  ): BatchStok =
    val nomorUrut = batchLama.size + 1
    val kodeBatch = f"BCH-$nomorUrut%03d"
    BatchStok(
      kodeBatch = kodeBatch,
      kodeBarang = kodeBarang,
      pemasok = pemasok.trim,
      jumlahMasuk = jumlah,
      jumlahTersisa = jumlah,
      tanggalMasuk = tanggal
    )

  //DISTRIBUSI & FIFO

  def validasiPermintaanDistribusi(
    kodeBarang: String,
    jumlahDiminta: Int,
    batches: List[BatchStok]
  ): Either[String, Int] =
    val totalTersedia = hitungTotalStok(kodeBarang, batches)
    if jumlahDiminta <= 0 then
      Left("Jumlah distribusi harus lebih dari 0.")
    else if jumlahDiminta > totalTersedia then
      Left(s"Stok tidak mencukupi. Tersedia: $totalTersedia, diminta: $jumlahDiminta")
    else
      Right(jumlahDiminta)

  def urutkanBatchFIFO(kodeBarang: String, batches: List[BatchStok]): List[BatchStok] =
    batches
      .filter(b => b.kodeBarang == kodeBarang && b.jumlahTersisa > 0)
      .sortBy(_.tanggalMasuk.toEpochDay)

  def alokasiFIFO(
    sisaPermintaan: Int,
    batchesUrut: List[BatchStok]
  ): (List[AlokasiBatch], List[BatchStok]) =
    (sisaPermintaan, batchesUrut) match
      case (0, sisaBatch) => (Nil, sisaBatch)
      case (_, Nil)       => (Nil, Nil)
      case (butuh, batchTerlama :: sisaBatch) =>
        val diambil      = math.min(butuh, batchTerlama.jumlahTersisa)
        val batchUpdated = batchTerlama.copy(jumlahTersisa = batchTerlama.jumlahTersisa - diambil)
        val alokasiIni   = AlokasiBatch(batchTerlama.kodeBatch, diambil)

        val (alokasiLanjutan, batchLanjutan) = alokasiFIFO(butuh - diambil, sisaBatch)
        (alokasiIni :: alokasiLanjutan, batchUpdated :: batchLanjutan)

  def terapkanPemotonganBatch(
    semuaBatch: List[BatchStok],
    batchTerupdate: List[BatchStok]
  ): List[BatchStok] =
    val petaUpdate = batchTerupdate.map(b => b.kodeBatch -> b).toMap
    semuaBatch.map(b => petaUpdate.getOrElse(b.kodeBatch, b))

  def buatDistribusibaru(
    daftarDistribusi: List[Distribusi],
    penerima: String,
    kodeBarang: String,
    jumlahDiminta: Int,
    rincian: List[AlokasiBatch],
    tanggal: LocalDate
  ): Distribusi =
    val idBaru = f"DIST-${daftarDistribusi.size + 1}%03d"
    Distribusi(
      idDistribusi = idBaru,
      penerima = penerima.trim,
      kodeBarang = kodeBarang,
      jumlahDiminta = jumlahDiminta,
      rincianBatch = rincian,
      status = "Diproses",
      tanggalDistribusi = tanggal
    )

  def ubahStatusBerikutnya(
    daftar: List[Distribusi],
    idDistribusi: String
  ): Either[String, List[Distribusi]] =
    daftar.find(_.idDistribusi == idDistribusi) match
      case None => Left(s"ID distribusi '$idDistribusi' tidak ditemukan")
      case Some(dist) =>
        val statusBaruEither = dist.status match
          case "Diproses" => Right("Dikirim")
          case "Dikirim"  => Right("Diterima")
          case "Diterima" => Left("Status tidak bisa diubah lagi")
          case other      => Left(s"Status tidak dikenali: $other")

        statusBaruEither.map { statusBaru =>
          daftar.map(d => if d.idDistribusi == idDistribusi then d.copy(status = statusBaru) else d)
        }

  //DASHBOARD & LAPORAN

  val stokMenipis: (Int, Int) => Boolean = (stokTotal, stokMin) => stokTotal <= stokMin
  val hitungNilai: (Int, Double) => Double = (stokTotal, harga) => stokTotal * harga

  case class RekapKategori(kategori: String, jumlahJenis: Int, totalStok: Int, totalNilai: Double)

  case class InfoBarangKritis(
    kode: String,
    nama: String,
    kategori: String,
    stokSaatIni: Int,
    stokMinimum: Int,
    nilaiPersediaan: Double
  )

  def rekapPerKategori(
    daftarBarang: List[Barang],
    daftarBatch: List[BatchStok],
    fnNilai: (Int, Double) => Double
  ): List[RekapKategori] =
    daftarBarang
      .groupBy(_.kategori)
      .map { case (kategori, items) =>
        val totalStok = items.map(b => hitungTotalStok(b.kode, daftarBatch)).foldLeft(0)(_ + _)
        val totalNilai = items
          .map(b => fnNilai(hitungTotalStok(b.kode, daftarBatch), b.harga))
          .foldLeft(0.0)(_ + _)
        RekapKategori(kategori, items.size, totalStok, totalNilai)
      }
      .toList
      .sortBy(_.kategori)

  def daftarBarangKritis(
    daftarBarang: List[Barang],
    daftarBatch: List[BatchStok],
    fnKritis: (Int, Int) => Boolean,
    fnNilai: (Int, Double) => Double,
    limit: Int = 10
  ): List[InfoBarangKritis] =
    daftarBarang
      .filter(b => fnKritis(hitungTotalStok(b.kode, daftarBatch), b.stokMinimum))
      .sortBy(b => hitungTotalStok(b.kode, daftarBatch))
      .map { b =>
        val stok = hitungTotalStok(b.kode, daftarBatch)
        InfoBarangKritis(b.kode, b.nama, b.kategori, stok, b.stokMinimum, fnNilai(stok, b.harga))
      }
      .take(limit)