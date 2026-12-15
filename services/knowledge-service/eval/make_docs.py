"""Generate the fictional sample documents used by the RAG eval set (one topic per page)."""
import sys
from pathlib import Path

from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import getSampleStyleSheet
from reportlab.platypus import PageBreak, Paragraph, SimpleDocTemplate, Spacer

DOCS = {
    "sop-cuti-karyawan.pdf": ("SOP Cuti dan Jam Kerja - PT Contoh Sejahtera", [
        ("Cuti Tahunan",
         "Karyawan berhak atas cuti tahunan sebanyak 12 hari kerja setelah masa kerja 12 bulan. "
         "Pengajuan cuti tahunan dilakukan minimal 7 hari kerja sebelumnya melalui formulir FRM-HR-01 "
         "di portal HRIS dan harus disetujui atasan langsung. Sisa cuti tahunan yang belum diambil dapat "
         "dibawa ke tahun berikutnya paling banyak 6 hari, dan sisa yang dibawa tersebut hangus jika tidak "
         "dipakai sampai tanggal 30 Juni."),
        ("Cuti Khusus dan Cuti Sakit",
         "Karyawan yang sakit lebih dari 2 hari berturut-turut wajib melampirkan surat keterangan dokter. "
         "Karyawan perempuan berhak atas cuti melahirkan selama 3 bulan. Karyawan laki-laki berhak atas cuti "
         "ayah selama 5 hari kerja saat istri melahirkan. Cuti menikah diberikan 3 hari kerja, dan cuti duka "
         "karena anggota keluarga inti meninggal dunia diberikan 2 hari kerja. Cuti khusus tidak memotong "
         "jatah cuti tahunan."),
        ("Kerja Jarak Jauh dan Lembur",
         "Kerja dari rumah (WFH) diperbolehkan paling banyak 2 hari per minggu dengan persetujuan atasan. "
         "Selama WFH karyawan wajib dapat dihubungi pada jam inti pukul 09.00 sampai 15.00 WIB. Lembur harus "
         "disetujui atasan sebelum dilaksanakan. Upah lembur dibayar 1,5 kali upah per jam untuk jam pertama "
         "dan 2 kali upah per jam untuk jam berikutnya, dengan batas lembur maksimal 3 jam per hari."),
    ]),
    "kebijakan-perjalanan-dinas.pdf": ("Kebijakan Perjalanan Dinas - PT Contoh Sejahtera", [
        ("Pengajuan Perjalanan Dinas",
         "Setiap perjalanan dinas diajukan dengan formulir FRM-FIN-07 dan harus disetujui atasan langsung "
         "serta kepala divisi. Pengajuan dilakukan paling lambat 5 hari kerja sebelum tanggal keberangkatan. "
         "Karyawan dapat meminta uang muka perjalanan paling banyak 70 persen dari estimasi biaya."),
        ("Uang Harian dan Akomodasi",
         "Uang harian perjalanan dinas dalam negeri sebesar Rp350.000 per hari, kecuali perjalanan di wilayah "
         "Jabodetabek yang tidak mendapat uang harian. Uang harian perjalanan dinas luar negeri sebesar "
         "Rp750.000 per hari. Biaya hotel dalam negeri paling tinggi Rp900.000 per malam. Tiket pesawat "
         "menggunakan kelas ekonomi; kelas bisnis hanya untuk penerbangan lebih dari 6 jam dengan persetujuan "
         "direktur."),
        ("Pertanggungjawaban Biaya",
         "Laporan perjalanan dinas beserta bukti pengeluaran diserahkan paling lambat 10 hari kerja setelah "
         "kembali. Jika bukti hilang, karyawan membuat surat pernyataan dengan nilai penggantian paling tinggi "
         "Rp500.000. Penggantian biaya (reimbursement) ditransfer paling lambat 14 hari kerja setelah laporan "
         "disetujui. Kelebihan uang muka wajib dikembalikan dalam 5 hari kerja."),
    ]),
    "kebijakan-keamanan-it.pdf": ("Kebijakan Keamanan Informasi - PT Contoh Sejahtera", [
        ("Kata Sandi dan Autentikasi",
         "Kata sandi akun kantor minimal 12 karakter dan merupakan kombinasi huruf besar, huruf kecil, angka "
         "dan simbol. Kata sandi wajib diganti setiap 90 hari dan tidak boleh sama dengan 5 kata sandi "
         "terakhir. Autentikasi multi-faktor (MFA) wajib diaktifkan untuk email dan VPN."),
        ("Perangkat Kerja",
         "Laptop kantor dienkripsi dengan BitLocker. Kehilangan laptop wajib dilaporkan ke helpdesk IT di "
         "ekstensi 1500 atau email it-helpdesk@contoh.co.id paling lambat 1x24 jam. Karyawan dilarang memasang "
         "perangkat lunak tanpa persetujuan tim IT. Penggunaan USB flashdisk diblokir kecuali perangkat "
         "tercantum dalam daftar pengecualian."),
        ("Phishing dan Klasifikasi Data",
         "Email yang mencurigakan diteruskan ke security@contoh.co.id lalu dihapus dari kotak masuk. Data "
         "perusahaan diklasifikasikan menjadi Publik, Internal, Rahasia dan Sangat Rahasia. Data berklasifikasi "
         "Rahasia tidak boleh dikirim ke email pribadi atau diunggah ke layanan AI publik."),
    ]),
}


def main(out_dir: str) -> None:
    out = Path(out_dir)
    out.mkdir(parents=True, exist_ok=True)
    styles = getSampleStyleSheet()
    for name, (title, pages) in DOCS.items():
        story = []
        for i, (heading, body) in enumerate(pages):
            story += [Paragraph(title, styles["Title"]), Spacer(1, 12),
                      Paragraph(f"{i + 1}. {heading}", styles["Heading2"]), Spacer(1, 6),
                      Paragraph(body, styles["BodyText"])]
            if i < len(pages) - 1:
                story.append(PageBreak())
        SimpleDocTemplate(str(out / name), pagesize=A4, title=title, author="Contoh (fiktif)").build(story)
        print("wrote", out / name)


if __name__ == "__main__":
    main(sys.argv[1])
