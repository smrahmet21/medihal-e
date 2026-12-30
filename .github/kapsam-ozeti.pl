# JaCoCo raporunu okur, GitHub çalışma özetine tablo ve pipeline sayfasına not yazar.
# Kullanım: perl .github/kapsam-ozeti.pl "Birim testleri"
use strict;
use warnings;

my $testler = shift or die "Hangi testlerin ölçüldüğü gerekli\n";
my $rapor = 'target/site/jacoco/jacoco.csv';
unless (-f $rapor) {
    print "Kapsam raporu yok, testler geçmemiş olabilir.\n";
    exit;
}

my %adlar = ('com.medihale' => 'Web uygulaması', 'com.medihale.ajan' => 'AI Agent');
my (%paket, %toplam);
open my $g, '<', $rapor or die "$rapor: $!\n";
chomp(my $ilk = <$g>);
my @sutunlar = split /,/, $ilk;
while (my $satir = <$g>) {
    chomp $satir;
    my %s;
    @s{@sutunlar} = split /,/, $satir;
    for my $sutun (qw(LINE_MISSED LINE_COVERED BRANCH_MISSED BRANCH_COVERED)) {
        $paket{$s{PACKAGE}}{$sutun} += $s{$sutun};
        $toplam{$sutun} += $s{$sutun};
    }
}
close $g;

sub yuzde {
    my ($k, $tur) = @_;
    my $hepsi = $k->{"${tur}_MISSED"} + $k->{"${tur}_COVERED"};
    return $hepsi ? sprintf('%%%.1f', 100 * $k->{"${tur}_COVERED"} / $hepsi) : '-';
}

my $sonuc = 'satır ' . yuzde(\%toplam, 'LINE') . ', dal ' . yuzde(\%toplam, 'BRANCH');
my $ozet = "\n### Kod kapsamı (JaCoCo)\n\nÖlçülen: $testler\n\n| Bölüm | Satır | Dal |\n|---|---|---|\n";
$ozet .= '| ' . ($adlar{$_} // $_) . ' | ' . yuzde($paket{$_}, 'LINE') . ' | ' . yuzde($paket{$_}, 'BRANCH') . " |\n" for sort keys %paket;
$ozet .= '| **Toplam** | **' . yuzde(\%toplam, 'LINE') . '** | **' . yuzde(\%toplam, 'BRANCH') . "** |\n";

if (my $yol = $ENV{GITHUB_STEP_SUMMARY}) {
    open my $o, '>>', $yol or die "$yol: $!\n";
    print $o $ozet;
    close $o;
}
(my $not = $sonuc) =~ s/%/%25/g; # GitHub mesajlarda % işaretini böyle bekliyor
print "$ozet\n::notice title=Kod kapsamı - $testler\::$not\n";
