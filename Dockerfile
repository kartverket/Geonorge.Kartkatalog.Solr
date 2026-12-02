FROM solr:10.1.0 AS solr-modules

FROM dhi.io/solr:10.1.0

ENV SOLR_HOME=/var/solr/data
ENV SOLR_MODULES=extraction,clustering,langid,analysis-extras
ENV LOG4J_PROPS=/opt/geonorge/log4j2-stdout.xml
ENV SOLR_REQUESTLOG_ENABLED=false
ENV GC_LOG_OPTS="-Xlog:gc*:stdout:time,uptime"

COPY --from=solr-modules --chown=0:0 /opt/solr/modules/extraction /opt/solr/modules/extraction
COPY --from=solr-modules --chown=0:0 /opt/solr/modules/clustering /opt/solr/modules/clustering
COPY --from=solr-modules --chown=0:0 /opt/solr/modules/langid /opt/solr/modules/langid
COPY --from=solr-modules --chown=0:0 /opt/solr/modules/analysis-extras /opt/solr/modules/analysis-extras

COPY --chown=0:0 --chmod=755 docker/init-solr-home.sh /docker-entrypoint-initdb.d/10-init-solr-home.sh
COPY --chown=0:0 docker/log4j2-stdout.xml /opt/geonorge/log4j2-stdout.xml
COPY --chown=0:0 solr/ /opt/geonorge/solr-home/

USER 0:0
RUN chown -R 150:150 /var/solr

EXPOSE 8983

USER 150:150

CMD ["solr-foreground", "--user-managed"]
