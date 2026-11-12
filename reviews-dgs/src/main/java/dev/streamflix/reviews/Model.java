package dev.streamflix.reviews;

/** Tipos do subgrafo agrupados para facilitar a leitura no laboratório. */
final class Model {

    private Model() {}

    /** O nome precisa coincidir com o tipo GraphQL: o DGS resolve o _Entity pelo nome da classe. */
    record Show(String id) {}

    record Review(String showId, String author, int stars, String comment) {}

    record Rating(double average, int votes) {}
}
