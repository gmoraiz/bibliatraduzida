# O Room instancia o banco do WorkManager por reflexão durante a inicialização.
# A regra da biblioteca preserva a classe, mas o R8 pode remover seu construtor.
-keep class androidx.work.impl.WorkDatabase_Impl {
    public <init>();
}
