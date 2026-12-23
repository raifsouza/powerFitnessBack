package br.com.powerfitness.api.common.util;

public final class CpfValidator {

    private CpfValidator() {
    }

    public static String sanitize(String cpf) {
        return cpf == null ? "" : cpf.replaceAll("\\D", "");
    }

    public static boolean isValid(String rawCpf) {
        String cpf = sanitize(rawCpf);
        if (cpf.length() != 11 || cpf.chars().distinct().count() == 1) {
            return false;
        }

        int d1 = calcDigit(cpf, 9, 10);
        int d2 = calcDigit(cpf, 10, 11);

        return d1 == Character.getNumericValue(cpf.charAt(9))
                && d2 == Character.getNumericValue(cpf.charAt(10));
    }

    private static int calcDigit(String cpf, int length, int weightStart) {
        int sum = 0;
        int weight = weightStart;
        for (int i = 0; i < length; i++) {
            sum += Character.getNumericValue(cpf.charAt(i)) * weight--;
        }
        int remainder = sum % 11;
        return remainder < 2 ? 0 : 11 - remainder;
    }
}